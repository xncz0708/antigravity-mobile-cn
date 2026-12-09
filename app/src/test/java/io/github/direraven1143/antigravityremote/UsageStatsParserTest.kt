package io.github.direraven1143.antigravityremote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageStatsParserTest {

    @Test
    fun classifyWindowAndPickPrimaryBucketsPreferActiveFamily() {
        val now = 1_700_000_000_000L
        val payload = """
            {
              "kind": "quota",
              "buckets": [
                {"bucketId": "gemini_5h", "displayName": "Gemini 5h", "window": "", "remainingFraction": 0.72, "resetAtEpochMs": ${now + 7200_000L}},
                {"bucketId": "claude_5h", "displayName": "Claude 5h", "window": "", "remainingFraction": 0.90, "resetAtEpochMs": ${now + 7200_000L}},
                {"bucketId": "gemini_weekly", "displayName": "Gemini Weekly", "window": "7d", "remainingFraction": 0.85, "resetAtEpochMs": ${now + 3 * 86400_000L}},
                {"bucketId": "claude_disabled_5h", "displayName": "Disabled", "window": "5h", "remainingFraction": 0.05, "resetAtEpochMs": ${now + 3600_000L}, "disabled": true}
              ]
            }
        """.trimIndent()

        val state = UsageStatsParser.mergeFromBridgeJson(UsageHudState(), payload, now)
        assertEquals(4, state.quotaBuckets.size)

        val (q5Gemini, qWkGemini) = UsageStatsFormatter.pickPrimaryBuckets(state.quotaBuckets, "gemini-4-hydrogen-high")
        assertNotNull(q5Gemini)
        assertEquals("gemini_5h", q5Gemini!!.bucketId)
        assertNotNull(qWkGemini)
        assertEquals("gemini_weekly", qWkGemini!!.bucketId)

        val (q5Claude, _) = UsageStatsFormatter.pickPrimaryBuckets(state.quotaBuckets, "claude-opus-5-5-high")
        assertEquals("claude_5h", q5Claude!!.bucketId)
    }

    @Test
    fun conversationMergePreservesTitleAndAccumulatesBoundedHistory() {
        var state = UsageHudState()
        val now = 1_700_000_000_000L
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """{"kind":"route","conversationId":"conv-1","title":"APK Upgrade","model":"gemini-4-neon"}""",
            now
        )
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """{"kind":"conversation","conversationId":"conv-1","estimatedContextTokens":120000,"maxContextTokens":1000000,"inputTokens":50000,"cacheReadTokens":450000,"outputTokens":12000,"thinkingTokens":8000,"generationCount":4,"estimatedCostUsd":0.42}""",
            now + 1000L
        )
        // Generic page title must not overwrite the real conversation title
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """{"kind":"route","conversationId":"conv-1","title":"Antigravity"}""",
            now + 2000L
        )

        val conv = state.conversations["conv-1"]
        assertNotNull(conv)
        assertEquals("APK Upgrade", conv!!.title)
        assertEquals("gemini-4-neon", conv.model)
        assertEquals(120000L, conv.estimatedContextTokens)
        assertEquals(0.12f, conv.contextFillRatio!!, 0.001f)
        assertEquals(90, UsageStatsFormatter.formatCacheHitPct(conv.inputTokens, conv.cacheReadTokens))
        assertEquals(62000L, conv.billableTokens)

        // Add 30 more conversations and verify cache cap of 25
        for (i in 2..31) {
            state = UsageStatsParser.mergeFromBridgeJson(
                state,
                """{"kind":"route","conversationId":"conv-$i","title":"Chat $i"}""",
                now + 3000L + i
            )
        }
        assertEquals(25, state.conversations.size)
        assertTrue(!state.conversations.containsKey("conv-1"))
    }

    @Test
    fun cacheJsonRoundTripAndFormatters() {
        val now = 1_700_000_000_000L
        var state = UsageHudState()
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """{"kind":"quota","buckets":[{"bucketId":"5h_pool","displayName":"5h Pool","window":"5h","remainingFraction":0.48,"resetAtEpochMs":${now + 5400_000L}}]}""",
            now
        )
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """{"kind":"conversation","conversationId":"abc-123","title":"Metrics","model":"gemini-4","estimatedContextTokens":250000,"maxContextTokens":500000,"inputTokens":1500,"cacheReadTokens":18500,"outputTokens":800,"estimatedCostUsd":0.125}""",
            now
        )

        val serialized = UsageStatsParser.toCacheJson(state)
        val restored = UsageStatsParser.fromCacheJson(serialized)
        assertEquals("abc-123", restored.activeConversationId)
        assertEquals(1, restored.quotaBuckets.size)
        assertEquals(0.48, restored.quotaBuckets[0].remainingFraction, 0.0001)
        assertEquals(250000L, restored.activeConversation!!.estimatedContextTokens)
        assertEquals(0.125, restored.activeConversation!!.estimatedCostUsd!!, 0.0001)

        assertEquals("950", UsageStatsFormatter.formatTokensCompact(950L))
        assertEquals("12.4k", UsageStatsFormatter.formatTokensCompact(12400L))
        assertEquals("158k", UsageStatsFormatter.formatTokensCompact(158200L))
        assertEquals("2.87M", UsageStatsFormatter.formatTokensCompact(2_870_000L))
        assertEquals("1h30m", UsageStatsFormatter.formatCountdown(now + 5400_000L, now))
        assertEquals("now", UsageStatsFormatter.formatCountdown(now - 1000L, now))
        assertNull(UsageStatsFormatter.formatCacheHitPct(0L, 0L))

        val (pill, sev) = UsageStatsFormatter.buildCompactPillLabel(restored, now)
        assertEquals("Ctx 50% · 5h 48%", pill)
        assertEquals("warn", sev)
    }

    @Test
    fun modelStatusDoesNotOverwriteAuthoritativeSummaryQuota() {
        val now = 1_700_000_000_000L
        var state = UsageStatsParser.mergeFromBridgeJson(
            UsageHudState(),
            """{"kind":"quota","source":"summary","buckets":[{"bucketId":"5h_pool","displayName":"5h Pool","window":"5h","remainingFraction":0.80,"resetAtEpochMs":${now + 3600_000L}},{"bucketId":"wk_pool","displayName":"Weekly Pool","window":"7d","remainingFraction":0.92,"resetAtEpochMs":${now + 4 * 86400_000L}}]}""",
            now
        )
        assertEquals(2, state.quotaBuckets.size)

        // Subsequent GetUserStatus ("model_status") must NOT wipe out authoritative 5h + weekly summary
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """{"kind":"quota","source":"model_status","buckets":[{"bucketId":"model_a","displayName":"Gemini 4","window":"","remainingFraction":0.75,"resetAtEpochMs":${now + 7200_000L}}]}""",
            now + 5000L
        )
        assertEquals(2, state.quotaBuckets.size)
        assertEquals("summary", state.quotaBuckets[0].source)
        assertEquals("wk_pool", state.quotaBuckets[1].bucketId)

        // Newer authoritative summary DOES replace it
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """{"kind":"quota","source":"summary","buckets":[{"bucketId":"5h_pool","displayName":"5h Pool","window":"5h","remainingFraction":0.60,"resetAtEpochMs":${now + 3500_000L}},{"bucketId":"wk_pool","displayName":"Weekly Pool","window":"7d","remainingFraction":0.88,"resetAtEpochMs":${now + 4 * 86400_000L}}]}""",
            now + 10_000L
        )
        assertEquals(0.60, state.quotaBuckets[0].remainingFraction, 0.0001)
    }

    @Test
    fun classifyWindowHandles168hAndMidRangeResetAsWeekly() {
        val now = 1_700_000_000_000L
        assertEquals("weekly", UsageStatsFormatter.classifyWindow("168h_pool", "168h", 0L, now))
        assertEquals("weekly", UsageStatsFormatter.classifyWindow("quota_pool", "P7D", 0L, now))
        assertEquals("weekly", UsageStatsFormatter.classifyWindow("pool_a", "", now + 12L * 3600_000L, now))
        assertEquals("5h", UsageStatsFormatter.classifyWindow("pool_b", "PT5H", 0L, now))
    }

    @Test
    fun legacyCacheSchemaV1IsDiscardedOnUpgrade() {
        val legacyJson = """{"activeConversationId":"conv-1","conversations":[{"conversationId":"conv-1","title":"Stale","inputTokens":9900}]}"""
        val restored = UsageStatsParser.fromCacheJson(legacyJson)
        assertTrue(restored.conversations.isEmpty())
        assertEquals("", restored.activeConversationId)
    }

    @Test
    fun titleOnlySummaryDoesNotHijackActiveConversationOrOverwriteTokens() {
        val now = 1_700_000_000_000L
        var state = UsageStatsParser.mergeFromBridgeJson(
            UsageHudState(),
            """{"kind":"route","conversationId":"active-1","title":"Main Chat"}""",
            now
        )
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """{"kind":"conversation","conversationId":"active-1","estimatedContextTokens":18050,"maxContextTokens":1000000,"inputTokens":50000,"outputTokens":1000}""",
            now + 1000L
        )
        // Summary stream arrives with titleOnly + setActive=false for an unvisited chat
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """{"kind":"conversation","conversationId":"other-2","title":"Other Chat","titleOnly":true,"setActive":false}""",
            now + 2000L
        )
        assertEquals("active-1", state.activeConversationId)
        assertNull(state.conversations["other-2"])
        assertEquals(18050L, state.conversations["active-1"]!!.estimatedContextTokens)

        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """{"kind":"conversation","conversationId":"active-1","title":"Renamed Chat","titleOnly":true,"setActive":false}""",
            now + 3000L
        )
        assertEquals("Renamed Chat", state.conversations["active-1"]!!.title)
        assertEquals(18050L, state.conversations["active-1"]!!.estimatedContextTokens)
        assertEquals(50000L, state.conversations["active-1"]!!.inputTokens)
    }

    @Test
    fun diagnosticsMergeTracksDcCountersAndQuotaStatus() {
        val s1 = UsageStatsParser.mergeFromBridgeJson(
            UsageHudState(),
            """{"kind":"diagnostics","diagnostics":{"openDataChannels":1,"dcTxMsgs":4,"dcRxMsgs":7,"quotaSummaryStatus":"ok(2b)","rpcHits":{"RetrieveUserQuotaSummary":1}}}"""
        )
        assertEquals(1, s1.diagnostics.openDataChannels)
        assertEquals(4, s1.diagnostics.dcTxMsgs)
        assertEquals(7, s1.diagnostics.dcRxMsgs)
        assertEquals("ok(2b)", s1.diagnostics.quotaSummaryStatus)

        // Blank status in subsequent diagnostics ping preserves prior quotaSummaryStatus
        val s2 = UsageStatsParser.mergeFromBridgeJson(
            s1,
            """{"kind":"diagnostics","diagnostics":{"dcTxMsgs":5,"dcRxMsgs":8,"quotaSummaryStatus":""}}"""
        )
        assertEquals(5, s2.diagnostics.dcTxMsgs)
        assertEquals("ok(2b)", s2.diagnostics.quotaSummaryStatus)
    }

    @Test
    fun normalizeConversationIdDeduplicatesSubpathsAndQueries() {
        val now = 1_700_000_000_000L
        val baseUuid = "bf9b4cc9-f7ea-4d33-b2c6-205a7579139b"
        var state = UsageStatsParser.mergeFromBridgeJson(
            UsageHudState(),
            """{"kind":"route","conversationId":"$baseUuid","title":"Main Chat"}""",
            now
        )
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """{"kind":"route","conversationId":"$baseUuid/files","title":"Main Chat"}""",
            now + 1000L
        )
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """{"kind":"conversation","conversationId":"$baseUuid?tab=plan","estimatedContextTokens":20204,"maxContextTokens":512000}""",
            now + 2000L
        )
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """{"kind":"conversation","conversationId":"${baseUuid.uppercase()}","inputTokens":15000,"outputTokens":2500,"generationCount":3}""",
            now + 3000L
        )
        assertEquals(1, state.conversations.size)
        assertEquals(baseUuid, state.activeConversationId)
        val conv = state.conversations[baseUuid]
        assertNotNull(conv)
        assertEquals("Main Chat", conv!!.title)
        assertEquals(20204L, conv.estimatedContextTokens)
        assertEquals(15000L, conv.inputTokens)
        assertEquals(3, conv.generationCount)
    }

    @Test
    fun cacheSchemaV2IsDiscardedOnUpgradeToV3() {
        val v2Json = """{"schemaVersion":2,"activeConversationId":"bf9b4cc9-f7ea-4d33-b2c6-205a7579139b","conversations":[{"conversationId":"bf9b4cc9-f7ea-4d33-b2c6-205a7579139b","title":"Dup"}]}"""
        val restored = UsageStatsParser.fromCacheJson(v2Json)
        assertTrue(restored.conversations.isEmpty())
        assertEquals("", restored.activeConversationId)
    }

    @Test
    fun diagnosticsMergeTracksGenMetaStatus() {
        val s1 = UsageStatsParser.mergeFromBridgeJson(
            UsageHudState(),
            """{"kind":"diagnostics","diagnostics":{"genMetaStatus":"ok(12c)"}}"""
        )
        assertEquals("ok(12c)", s1.diagnostics.genMetaStatus)

        val s2 = UsageStatsParser.mergeFromBridgeJson(
            s1,
            """{"kind":"diagnostics","diagnostics":{"genMetaStatus":""}}"""
        )
        assertEquals("ok(12c)", s2.diagnostics.genMetaStatus)
    }

    @Test
    fun collapseDisplayBucketsMergesSharedModelStatusPools() {
        val resetGemini = 1_700_000_000_000L + 25L * 60_000L
        val resetOther = 1_700_000_000_000L + (4L * 60L + 54L) * 60_000L

        val uniformGemini = listOf(
            "Gemini 3.8 Flash (Low)",
            "Gemini 3.8 Flash (Medium)",
            "Gemini 3.8 Flash (High)",
            "Orchestrator (Argon)",
            "Orchestrator (Carbon)",
            "Orchestrator (Neon)",
            "Gemini 4 Hydrogen (Low)",
            "Gemini 4 Hydrogen (Medium)",
            "Gemini 4 Hydrogen (XHigh)"
        ).mapIndexed { idx, name ->
            QuotaBucketSnapshot("gem_$idx", name, "5h", 0.26, resetGemini, source = "model_status")
        }
        val claudeAndGpt = listOf(
            QuotaBucketSnapshot("cl_1", "Claude Sonnet 5.5 (High)", "5h", 1.0, resetOther, source = "model_status"),
            QuotaBucketSnapshot("cl_2", "Claude Opus 5.5 (Low)", "5h", 1.0, resetOther, source = "model_status"),
            QuotaBucketSnapshot("gpt_1", "GPT-OSS 120B (Medium)", "5h", 1.0, resetOther, source = "model_status")
        )
        val collapsed1 = UsageStatsFormatter.collapseDisplayBuckets(uniformGemini + claudeAndGpt)
        assertEquals(3, collapsed1.size)
        assertEquals("Gemini", collapsed1[0].displayName)
        assertEquals(0.26, collapsed1[0].remainingFraction, 0.0001)
        assertEquals("Claude", collapsed1[1].displayName)
        assertEquals(1.0, collapsed1[1].remainingFraction, 0.0001)
        assertEquals("GPT-OSS 120B", collapsed1[2].displayName)

        // Different fraction on Flash keeps it separate while Hydrogen + Orchestrator merge
        val splitGemini = listOf(
            QuotaBucketSnapshot("f_1", "Gemini 3.8 Flash (Low)", "5h", 0.80, resetGemini, source = "model_status"),
            QuotaBucketSnapshot("f_2", "Gemini 3.8 Flash (High)", "5h", 0.80, resetGemini, source = "model_status"),
            QuotaBucketSnapshot("h_1", "Gemini 4 Hydrogen (Low)", "5h", 0.26, resetGemini, source = "model_status"),
            QuotaBucketSnapshot("o_1", "Orchestrator (Neon)", "5h", 0.26, resetGemini, source = "model_status")
        )
        val collapsed2 = UsageStatsFormatter.collapseDisplayBuckets(splitGemini)
        assertEquals(2, collapsed2.size)
        assertEquals("Gemini", collapsed2[0].displayName)
        assertEquals(0.26, collapsed2[0].remainingFraction, 0.0001)
        assertEquals("Gemini 3.8 Flash", collapsed2[1].displayName)
        assertEquals(0.80, collapsed2[1].remainingFraction, 0.0001)

        // Official summary buckets must stay intact
        val summaries = listOf(
            QuotaBucketSnapshot("sum_5h_a", "Gemini · 5h", "5h", 0.26, resetGemini, source = "summary"),
            QuotaBucketSnapshot("sum_5h_b", "Gemini Backup · 5h", "5h", 0.26, resetGemini, source = "summary"),
            QuotaBucketSnapshot("sum_wk", "Gemini · Weekly", "weekly", 0.75, resetOther + 86_400_000L, source = "summary")
        )
        val collapsedSummary = UsageStatsFormatter.collapseDisplayBuckets(summaries)
        assertEquals(3, collapsedSummary.size)
    }

    @Test
    fun compactPillIncludesBoth5hAndWeeklyLimits() {
        val now = 1_700_000_000_000L
        var state = UsageHudState()
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """
                {
                  "kind": "quota",
                  "source": "summary",
                  "buckets": [
                    {"bucketId": "gemini-5h", "displayName": "gemini-5h", "window": "5h", "remainingFraction": 1.0, "resetAtEpochMs": ${now + 14_400_000L}},
                    {"bucketId": "gemini-weekly", "displayName": "gemini-weekly", "window": "weekly", "remainingFraction": 0.78, "resetAtEpochMs": ${now + 500_000_000L}}
                  ]
                }
            """.trimIndent(),
            now
        )
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """{"kind":"conversation","conversationId":"conv-wk","title":"Chat","model":"Gemini 4 Hydrogen (Orchestrator)","estimatedContextTokens":168960,"maxContextTokens":512000}""",
            now
        )

        val (pill, sev) = UsageStatsFormatter.buildCompactPillLabel(state, now)
        assertEquals("Ctx 33% · 5h 100% · Wk 78%", pill)
        assertEquals("ok", sev)

        // Low weekly quota should escalate severity even when 5h is 100%
        val lowWeekly = state.copy(
            quotaBuckets = state.quotaBuckets.map {
                if (it.windowKind == "weekly") it.copy(remainingFraction = 0.15) else it
            }
        )
        val (pillLow, sevLow) = UsageStatsFormatter.buildCompactPillLabel(lowWeekly, now)
        assertEquals("Ctx 33% · 5h 100% · Wk 15%", pillLow)
        assertEquals("danger", sevLow)
    }

    @Test
    fun breakdownLastTurnCacheAndBurnRateRoundTrip() {
        val now = 1_700_000_000_000L
        var state = UsageHudState()
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """
                {
                  "kind": "conversation",
                  "conversationId": "conv-lens",
                  "title": "Lens Metrics",
                  "model": "Gemini 4 Neon",
                  "estimatedContextTokens": 280000,
                  "maxContextTokens": 512000,
                  "inputTokens": 12000,
                  "cacheReadTokens": 268000,
                  "outputTokens": 4500,
                  "generationCount": 12,
                  "breakdown": {
                    "messages": 264000,
                    "toolsMcp": 8500,
                    "system": 3900,
                    "rulesSkills": 3000,
                    "other": 600
                  },
                  "lastTurnCacheHitPct": 42,
                  "prevTurnCacheHitPct": 96,
                  "cacheDropReason": "TTL / prefix shift",
                  "burnRatePerCall": 11600
                }
            """.trimIndent(),
            now
        )

        val restored = UsageStatsParser.fromCacheJson(UsageStatsParser.toCacheJson(state))
        val conv = restored.activeConversation
        assertNotNull(conv)
        assertEquals(280000L, conv!!.breakdown!!.total)
        assertEquals(264000L, conv.breakdown!!.messages)
        assertEquals(8500L, conv.breakdown!!.toolsMcp)
        assertEquals(42, conv.lastTurnCacheHitPct)
        assertEquals(96, conv.prevTurnCacheHitPct)
        assertEquals(54, conv.cacheDropDeltaPp)
        assertEquals("TTL / prefix shift", conv.cacheDropReason)
        assertEquals(11600L, conv.burnRatePerCall)
        assertEquals(20, conv.estimatedCallsLeft)
    }

    @Test
    fun autoCompactPolicyGuardsThresholdLedgerLockAndPostCompactRearm() {
        val now = 1_700_000_000_000L
        val conv = ConversationUsageSnapshot(
            conversationId = "bf9b4cc9-f7ea-4d33-b2c6-205a7579139b",
            title = "Chat",
            model = "Gemini 4 Neon",
            estimatedContextTokens = 310_000L,
            maxContextTokens = 512_000L,
            inputTokens = 10_000L,
            cacheReadTokens = 300_000L,
            outputTokens = 1_000L,
            thinkingTokens = 0L,
            responseTokens = 0L,
            generationCount = 15,
            estimatedCostUsd = null,
            updatedAtEpochMs = now,
            contextSource = "gen_meta"
        )

        // Triggers above threshold when unlocked
        assertTrue(AutoCompactPolicy.shouldTrigger(true, conv, 300_000L, emptyMap()))
        // Skips when disabled, placeholder active ID, or below threshold
        assertFalse(AutoCompactPolicy.shouldTrigger(false, conv, 300_000L, emptyMap()))
        assertFalse(AutoCompactPolicy.shouldTrigger(true, conv.copy(conversationId = "__active__"), 300_000L, emptyMap()))
        assertFalse(AutoCompactPolicy.shouldTrigger(true, conv.copy(estimatedContextTokens = 299_000L), 300_000L, emptyMap()))

        // Once recorded in ledger, stays locked even across hours and +1 summarizer generation at 310k
        val locked = AutoCompactPolicy.recordCompacted(emptyMap(), conv.conversationId, now, 15, 310_000L)
        assertFalse(AutoCompactPolicy.shouldTrigger(true, conv, 300_000L, locked))
        val afterSummarizer = AutoCompactPolicy.reconcileLedger(
            locked,
            mapOf(conv.conversationId to conv.copy(generationCount = 16)),
            300_000L,
            now + 600_000L
        )
        assertFalse(AutoCompactPolicy.shouldTrigger(true, conv.copy(generationCount = 16), 300_000L, afterSummarizer))

        // Re-arms only after real post-compact drop (<70% of pre-compact and <85% of threshold), then triggers if regrown
        val afterDrop = AutoCompactPolicy.reconcileLedger(
            afterSummarizer,
            mapOf(conv.conversationId to conv.copy(estimatedContextTokens = 24_000L, generationCount = 17)),
            300_000L,
            now + 620_000L
        )
        assertTrue(AutoCompactPolicy.shouldTrigger(true, conv.copy(generationCount = 40), 300_000L, afterDrop))
    }

    @Test
    fun contextDropsDownPostCompactAndUpdatesCompactPill() {
        val now = 1_700_000_000_000L
        var state = UsageHudState()
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """
                {
                  "kind": "conversation",
                  "conversationId": "bf9b4cc9-f7ea-4d33-b2c6-205a7579139b",
                  "title": "Sharing and Improving Custom APK",
                  "model": "Gemini 4 Neon",
                  "estimatedContextTokens": 399360,
                  "maxContextTokens": 512000,
                  "generationCount": 388
                }
            """.trimIndent(),
            now
        )
        assertEquals("Ctx 78%", UsageStatsFormatter.buildCompactPillLabel(state, now).first)

        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """
                {
                  "kind": "conversation",
                  "conversationId": "bf9b4cc9-f7ea-4d33-b2c6-205a7579139b",
                  "estimatedContextTokens": 109161,
                  "maxContextTokens": 512000,
                  "generationCount": 390,
                  "cacheDropReason": "post-compact"
                }
            """.trimIndent(),
            now + 5_000L
        )
        assertEquals(109161L, state.activeConversation?.estimatedContextTokens)
        assertEquals("Ctx 21%", UsageStatsFormatter.buildCompactPillLabel(state, now + 5_000L).first)
    }

    @Test
    fun staleContextWindowUsageDoesNotRevertPostCompactDrop() {
        val now = 1_700_000_000_000L
        val cid = "a41015d4-1dfd-49d8-81b2-e37fe94df643"
        var state = UsageHudState()

        // Pre-compact state at 482k / 500k (Ctx 96%)
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """
                {
                  "kind": "conversation",
                  "conversationId": "$cid",
                  "title": "Home Assistant Solar",
                  "model": "Gemini 4 Neon",
                  "estimatedContextTokens": 482000,
                  "maxContextTokens": 500000,
                  "generationCount": 472,
                  "contextSource": "cwu"
                }
            """.trimIndent(),
            now
        )
        assertEquals(482_000L, state.activeConversation?.estimatedContextTokens)

        // Post-compact gen_metadata turn drops context to 78k (Ctx 16%)
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """
                {
                  "kind": "conversation",
                  "conversationId": "$cid",
                  "estimatedContextTokens": 78000,
                  "maxContextTokens": 500000,
                  "generationCount": 509,
                  "lastTurnCacheHitPct": 12,
                  "prevTurnCacheHitPct": 96,
                  "cacheDropReason": "post-compact",
                  "contextSource": "gen_meta",
                  "breakdown": {"messages": 62000, "toolsMcp": 8000, "system": 4000, "rulesSkills": 3000, "other": 1000}
                }
            """.trimIndent(),
            now + 10_000L
        )
        assertEquals(78_000L, state.activeConversation?.estimatedContextTokens)
        assertEquals("Ctx 16%", UsageStatsFormatter.buildCompactPillLabel(state, now + 10_000L).first)

        // Stale ContextWindowUsage (same gen or omitted gen) must NOT revert 78k back to 482k
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """
                {
                  "kind": "conversation",
                  "conversationId": "$cid",
                  "estimatedContextTokens": 482000,
                  "maxContextTokens": 500000,
                  "generationCount": 509,
                  "contextSource": "cwu"
                }
            """.trimIndent(),
            now + 12_000L
        )
        assertEquals(78_000L, state.activeConversation?.estimatedContextTokens)
        assertEquals("Ctx 16%", UsageStatsFormatter.buildCompactPillLabel(state, now + 12_000L).first)

        // Stale ContextWindowUsage even on next turn before gen_meta arrives must NOT jump 78k -> 482k
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """
                {
                  "kind": "conversation",
                  "conversationId": "$cid",
                  "estimatedContextTokens": 482000,
                  "maxContextTokens": 500000,
                  "generationCount": 510,
                  "contextSource": "cwu"
                }
            """.trimIndent(),
            now + 15_000L
        )
        assertEquals(78_000L, state.activeConversation?.estimatedContextTokens)

        // Stale untagged CWU payload (legacy format without contextSource) also must NOT revert post-compact
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """
                {
                  "kind": "conversation",
                  "conversationId": "$cid",
                  "estimatedContextTokens": 482000,
                  "maxContextTokens": 500000
                }
            """.trimIndent(),
            now + 16_000L
        )
        assertEquals(78_000L, state.activeConversation?.estimatedContextTokens)

        // Cache round-trip preserves contextSource so stale CWU after restart still cannot revert
        val restored = UsageStatsParser.fromCacheJson(UsageStatsParser.toCacheJson(state))
        val afterRestartStale = UsageStatsParser.mergeFromBridgeJson(
            restored,
            """
                {
                  "kind": "conversation",
                  "conversationId": "$cid",
                  "estimatedContextTokens": 482000,
                  "maxContextTokens": 500000,
                  "contextSource": "cwu"
                }
            """.trimIndent(),
            now + 20_000L
        )
        assertEquals(78_000L, afterRestartStale.activeConversation?.estimatedContextTokens)

        // Authoritative gen_meta update on a new turn DOES advance context normally (78k -> 94k)
        val afterNewGenMeta = UsageStatsParser.mergeFromBridgeJson(
            afterRestartStale,
            """
                {
                  "kind": "conversation",
                  "conversationId": "$cid",
                  "estimatedContextTokens": 94000,
                  "maxContextTokens": 500000,
                  "generationCount": 511,
                  "lastTurnCacheHitPct": 88,
                  "cacheDropReason": "",
                  "contextSource": "gen_meta"
                }
            """.trimIndent(),
            now + 25_000L
        )
        assertEquals(94_000L, afterNewGenMeta.activeConversation?.estimatedContextTokens)
        assertEquals("Ctx 19%", UsageStatsFormatter.buildCompactPillLabel(afterNewGenMeta, now + 25_000L).first)
    }

    @Test
    fun compactPillSegmentsColorEachStatIndependently() {
        val now = 1_700_000_000_000L
        var state = UsageHudState()
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """
                {
                  "kind": "quota",
                  "source": "summary",
                  "buckets": [
                    {"bucketId": "gemini-5h", "displayName": "gemini-5h", "window": "5h", "remainingFraction": 1.0, "resetAtEpochMs": ${now + 14_400_000L}},
                    {"bucketId": "gemini-weekly", "displayName": "gemini-weekly", "window": "weekly", "remainingFraction": 0.15, "resetAtEpochMs": ${now + 500_000_000L}}
                  ]
                }
            """.trimIndent(),
            now
        )
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """{"kind":"conversation","conversationId":"conv-seg","title":"Chat","model":"Gemini 4 Neon","estimatedContextTokens":168960,"maxContextTokens":512000}""",
            now
        )

        // Only Wk is low (15% -> danger); Ctx (33%) and 5h (100%) must remain "ok"
        val segs1 = UsageStatsFormatter.buildCompactPillSegments(state, now)
        assertEquals(3, segs1.size)
        assertEquals(CompactPillSegment("Ctx 33%", "ok"), segs1[0])
        assertEquals(CompactPillSegment("5h 100%", "ok"), segs1[1])
        assertEquals(CompactPillSegment("Wk 15%", "danger"), segs1[2])

        // Only Ctx is elevated (68% -> warn); 5h (100%) and Wk (80%) must remain "ok"
        val ctxWarnState = state.copy(
            conversations = state.conversations.mapValues { (_, v) ->
                v.copy(estimatedContextTokens = 348_160L)
            },
            quotaBuckets = state.quotaBuckets.map { b ->
                if (b.windowKind == "weekly") b.copy(remainingFraction = 0.80) else b
            }
        )
        val segs2 = UsageStatsFormatter.buildCompactPillSegments(ctxWarnState, now)
        assertEquals(CompactPillSegment("Ctx 68%", "warn"), segs2[0])
        assertEquals(CompactPillSegment("5h 100%", "ok"), segs2[1])
        assertEquals(CompactPillSegment("Wk 80%", "ok"), segs2[2])

        val json = UsageStatsFormatter.compactPillSegmentsToJson(segs2)
        assertTrue(json.contains("\"Ctx 68%\""))
        assertTrue(json.contains("\"warn\""))
        assertTrue(json.contains("\"5h 100%\""))
    }

    @Test
    fun realContextUpdatesImmediatelyOnNextTurnAndRejectsTrailingStaleCwu() {
        val now = 1_700_000_000_000L
        val cid = "f582d19e-776b-4cd7-bc11-aba4f4795106"
        var state = UsageHudState()

        // Pre-compact state at 350,760 / 512,000 (Ctx 69%), no artificial placeholder
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """
                {
                  "kind": "conversation",
                  "conversationId": "$cid",
                  "title": "Tuya Device Troubleshooting Steps",
                  "model": "Orchestrator (Neon)",
                  "estimatedContextTokens": 350760,
                  "maxContextTokens": 512000,
                  "generationCount": 45,
                  "contextSource": "cwu"
                }
            """.trimIndent(),
            now
        )
        assertEquals(CompactPillSegment("Ctx 69%", "warn"), UsageStatsFormatter.buildCompactPillSegments(state, now)[0])

        // compact_triggered does NOT inject a fake "Ctx compact" placeholder into the HUD
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """{"kind":"compact_triggered","conversationId":"$cid"}""",
            now + 1_000L
        )
        assertEquals(350_760L, state.activeConversation!!.estimatedContextTokens)
        assertEquals(CompactPillSegment("Ctx 69%", "warn"), UsageStatsFormatter.buildCompactPillSegments(state, now + 1_000L)[0])

        // Next real assistant turn (generationCount 46) immediately updates HUD to real reduced context (22,521 -> Ctx 4%)
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """
                {
                  "kind": "conversation",
                  "conversationId": "$cid",
                  "estimatedContextTokens": 22521,
                  "maxContextTokens": 512000,
                  "generationCount": 46,
                  "lastTurnCacheHitPct": 15,
                  "prevTurnCacheHitPct": 96,
                  "cacheDropReason": "post-compact",
                  "contextSource": "gen_meta"
                }
            """.trimIndent(),
            now + 15_000L
        )
        assertEquals(22_521L, state.activeConversation!!.estimatedContextTokens)
        assertEquals(CompactPillSegment("Ctx 4%", "ok"), UsageStatsFormatter.buildCompactPillSegments(state, now + 15_000L)[0])

        // Trailing stale CWU frame at 350,760 must NOT revert the real 22,521 gen_meta context
        state = UsageStatsParser.mergeFromBridgeJson(
            state,
            """
                {
                  "kind": "conversation",
                  "conversationId": "$cid",
                  "estimatedContextTokens": 350760,
                  "maxContextTokens": 512000,
                  "generationCount": 46,
                  "contextSource": "cwu"
                }
            """.trimIndent(),
            now + 16_000L
        )
        assertEquals(22_521L, state.activeConversation!!.estimatedContextTokens)
        assertEquals(CompactPillSegment("Ctx 4%", "ok"), UsageStatsFormatter.buildCompactPillSegments(state, now + 16_000L)[0])
    }

    @Test
    fun autoCompactLedgerBlocksRepeatCompactionAcrossMultiChatHoursReloadsAndSummarizerUntilRealDrop() {
        val now = 1_796_096_800_000L
        val tuyaCid = "f582d19e-776b-4cd7-bc11-aba4f4795106"
        val apkCid = "bf9b4cc9-f7ea-4d33-b2c6-205a7579139b"

        val tuyaHigh = ConversationUsageSnapshot(
            conversationId = tuyaCid,
            title = "Tuya Device Troubleshooting Steps",
            model = "Orchestrator (Neon)",
            estimatedContextTokens = 350_760L,
            maxContextTokens = 512_000L,
            inputTokens = 1_659_380L,
            cacheReadTokens = 10_079_841L,
            outputTokens = 80_846L,
            thinkingTokens = 0L,
            responseTokens = 80_846L,
            generationCount = 45,
            estimatedCostUsd = null,
            updatedAtEpochMs = now,
            contextSource = "gen_meta"
        )

        // Cached / pre-live startup state must NEVER trigger auto-compact
        assertFalse(
            AutoCompactPolicy.shouldTrigger(
                enabled = true,
                active = tuyaHigh,
                thresholdTokens = 300_000L,
                ledger = emptyMap(),
                hasLiveContext = false
            )
        )

        // Stale CWU source must NEVER trigger auto-compact even when live
        assertFalse(
            AutoCompactPolicy.shouldTrigger(
                enabled = true,
                active = tuyaHigh.copy(contextSource = "cwu"),
                thresholdTokens = 300_000L,
                ledger = emptyMap(),
                hasLiveContext = true
            )
        )

        // Uncompacted live gen_meta conversation >= threshold triggers once
        assertTrue(
            AutoCompactPolicy.shouldTrigger(
                enabled = true,
                active = tuyaHigh,
                thresholdTokens = 300_000L,
                ledger = emptyMap(),
                hasLiveContext = true
            )
        )

        // Record Tuya compaction, then compact a SECOND conversation (APK chat) — Tuya must stay locked!
        var ledger = AutoCompactPolicy.recordCompacted(
            ledger = emptyMap(),
            conversationId = tuyaCid,
            nowMs = now,
            generationCount = 45,
            contextTokens = 350_760L
        )
        ledger = AutoCompactPolicy.recordCompacted(
            ledger = ledger,
            conversationId = apkCid,
            nowMs = now + 3_600_000L,
            generationCount = 826,
            contextTokens = 371_000L
        )

        // JSON persistence round-trip preserves BOTH conversations
        val decoded = AutoCompactPolicy.decodeLedgerJson(AutoCompactPolicy.encodeLedgerJson(ledger))
        assertEquals(2, decoded.size)

        // 16 hours later, reload emits CWU with generationCount = 0 (before gen_meta loads): STILL blocked!
        val tuyaReloadZeroGen = tuyaHigh.copy(generationCount = 0, updatedAtEpochMs = now + 57_600_000L)
        val afterZeroGen = AutoCompactPolicy.reconcileLedger(
            ledger = decoded,
            conversations = mapOf(tuyaCid to tuyaReloadZeroGen),
            thresholdTokens = 300_000L,
            nowMs = now + 57_600_000L
        )
        assertFalse(
            AutoCompactPolicy.shouldTrigger(
                enabled = true,
                active = tuyaReloadZeroGen,
                thresholdTokens = 300_000L,
                ledger = afterZeroGen,
                hasLiveContext = true
            )
        )

        // SYSTEM CHECKPOINT summarizer call (+1 genCount, 318k or 320k tokens with 99% or 0% cache hit): STILL blocked!
        val summarizerSnap = tuyaHigh.copy(
            estimatedContextTokens = 318_664L,
            generationCount = 46,
            lastTurnCacheHitPct = 0,
            contextSource = "gen_meta",
            updatedAtEpochMs = now + 57_620_000L
        )
        val afterSummarizer = AutoCompactPolicy.reconcileLedger(
            ledger = afterZeroGen,
            conversations = mapOf(tuyaCid to summarizerSnap),
            thresholdTokens = 300_000L,
            nowMs = now + 57_620_000L
        )
        assertTrue(tuyaCid in afterSummarizer)
        assertFalse(
            AutoCompactPolicy.shouldTrigger(
                enabled = true,
                active = summarizerSnap,
                thresholdTokens = 300_000L,
                ledger = afterSummarizer,
                hasLiveContext = true
            )
        )

        // Next real user turn drops context to 22,400 tokens -> re-arms Tuya (while keeping APK chat locked!)
        val tuyaPostTurn = tuyaHigh.copy(
            estimatedContextTokens = 22_400L,
            generationCount = 47,
            contextSource = "gen_meta",
            updatedAtEpochMs = now + 58_000_000L
        )
        val afterRealDrop = AutoCompactPolicy.reconcileLedger(
            ledger = afterSummarizer,
            conversations = mapOf(tuyaCid to tuyaPostTurn),
            thresholdTokens = 300_000L,
            nowMs = now + 58_000_000L
        )
        assertFalse(tuyaCid in afterRealDrop)
        assertTrue(apkCid in afterRealDrop)

        // Many turns later, when Tuya climbs back above 300k (e.g. 312k), auto-compact triggers once again
        val tuyaRegrown = tuyaPostTurn.copy(
            estimatedContextTokens = 312_000L,
            generationCount = 95,
            updatedAtEpochMs = now + 90_000_000L
        )
        assertTrue(
            AutoCompactPolicy.shouldTrigger(
                enabled = true,
                active = tuyaRegrown,
                thresholdTokens = 300_000L,
                ledger = afterRealDrop,
                hasLiveContext = true
            )
        )
    }

    @Test
    fun manualCompactAtLowContextUnlocksSoThreadAutoCompactsWhenRegrownAbove300k() {
        val now = 1_750_000_000_000L
        val cid = "bf9b4cc9-f7ea-4d33-b2c6-205a7579139b"
        val staleHighCid = "tuya-high-stays-locked"

        var ledger = AutoCompactPolicy.recordCompacted(
            ledger = emptyMap(),
            conversationId = cid,
            nowMs = now,
            generationCount = 997,
            contextTokens = 27_630L
        )
        ledger = AutoCompactPolicy.recordCompacted(
            ledger = ledger,
            conversationId = staleHighCid,
            nowMs = now,
            generationCount = 45,
            contextTokens = 353_000L
        )

        val lowSettledSnap = ConversationUsageSnapshot(
            conversationId = cid,
            title = "APK Chat",
            model = "Gemini",
            estimatedContextTokens = 27_630L,
            maxContextTokens = 512_000L,
            inputTokens = 100L,
            cacheReadTokens = 100L,
            outputTokens = 100L,
            thinkingTokens = 0L,
            responseTokens = 0L,
            generationCount = 997,
            estimatedCostUsd = null,
            updatedAtEpochMs = now + 10_000L,
            contextSource = "gen_meta"
        )
        val staleHighSnap = lowSettledSnap.copy(
            conversationId = staleHighCid,
            estimatedContextTokens = 353_000L,
            generationCount = 45
        )
        val reconciledLow = AutoCompactPolicy.reconcileLedger(
            ledger = ledger,
            conversations = mapOf(cid to lowSettledSnap, staleHighCid to staleHighSnap),
            thresholdTokens = 300_000L,
            nowMs = now + 10_000L
        )
        // Low-context manual compact unlocks once settled; high-context thread stays locked
        assertFalse(cid in reconciledLow)
        assertTrue(staleHighCid in reconciledLow)

        // Also unlocks an already-regrown 314k thread whose persisted ledger baseline was < 255k
        val regrown314k = lowSettledSnap.copy(
            estimatedContextTokens = 314_000L,
            generationCount = 1080,
            updatedAtEpochMs = now + 3_600_000L
        )
        val reconciledRegrown = AutoCompactPolicy.reconcileLedger(
            ledger = ledger,
            conversations = mapOf(cid to regrown314k, staleHighCid to staleHighSnap),
            thresholdTokens = 300_000L,
            nowMs = now + 3_600_000L
        )
        assertFalse(cid in reconciledRegrown)
        assertTrue(staleHighCid in reconciledRegrown)
        assertTrue(
            AutoCompactPolicy.shouldTrigger(
                enabled = true,
                active = regrown314k,
                thresholdTokens = 300_000L,
                ledger = reconciledRegrown,
                hasLiveContext = true
            )
        )
    }

    @Test
    fun staleCwuNeverTriggersOrUnlocksAutoCompactAndLiveGenMetaPayloadFiltersCorrectly() {
        val now = 1_760_000_000_000L
        val cid = "bf9b4cc9-f7ea-4d33-b2c6-205a7579139b"
        val staleCwu314k = ConversationUsageSnapshot(
            conversationId = cid,
            title = "APK Chat",
            model = "Gemini",
            estimatedContextTokens = 314_000L,
            maxContextTokens = 512_000L,
            inputTokens = 20_000_000L,
            cacheReadTokens = 236_000_000L,
            outputTokens = 1_800_000L,
            thinkingTokens = 0L,
            responseTokens = 0L,
            generationCount = 1165,
            estimatedCostUsd = null,
            updatedAtEpochMs = now,
            contextSource = "cwu"
        )

        // Stale CWU or empty source must NEVER trigger auto-compact even with empty ledger
        assertFalse(AutoCompactPolicy.shouldTrigger(true, staleCwu314k, 300_000L, emptyMap(), hasLiveContext = true))
        assertFalse(AutoCompactPolicy.shouldTrigger(true, staleCwu314k.copy(contextSource = ""), 300_000L, emptyMap(), hasLiveContext = true))

        // Stale CWU must NEVER unlock a low-baseline ledger entry
        val lowLedger = AutoCompactPolicy.recordCompacted(emptyMap(), cid, now - 60_000L, 1160, 23_619L)
        val afterCwu = AutoCompactPolicy.reconcileLedger(
            ledger = lowLedger,
            conversations = mapOf(cid to staleCwu314k),
            thresholdTokens = 300_000L,
            nowMs = now
        )
        assertTrue(cid in afterCwu)

        // Real gen_meta payload filter accepts only live non-titleOnly gen_meta updates with >0 tokens
        assertTrue(
            UsageStatsParser.isLiveGenMetaPayload(
                """{"kind":"conversation","conversationId":"$cid","estimatedContextTokens":314000,"contextSource":"gen_meta"}"""
            )
        )
        assertFalse(
            UsageStatsParser.isLiveGenMetaPayload(
                """{"kind":"conversation","conversationId":"$cid","estimatedContextTokens":314000,"contextSource":"cwu"}"""
            )
        )
        assertFalse(
            UsageStatsParser.isLiveGenMetaPayload(
                """{"kind":"conversation","conversationId":"$cid","estimatedContextTokens":314000,"contextSource":"gen_meta","titleOnly":true}"""
            )
        )
        assertFalse(
            UsageStatsParser.isLiveGenMetaPayload(
                """{"kind":"route","conversationId":"$cid"}"""
            )
        )
    }
}
