package io.github.direraven1143.antigravityremote

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Immutable snapshot of one global quota bucket (e.g. 5-hour or weekly pool).
 */
data class QuotaBucketSnapshot(
    val bucketId: String,
    val displayName: String,
    val windowKind: String,
    val remainingFraction: Double,
    val resetAtEpochMs: Long,
    val disabled: Boolean = false,
    val source: String = "summary"
)

/**
 * Five-category breakdown of active context window tokens (from TopLevelTokenGroup).
 */
data class ContextBreakdown(
    val messages: Long = 0L,
    val toolsMcp: Long = 0L,
    val system: Long = 0L,
    val rulesSkills: Long = 0L,
    val other: Long = 0L
) {
    val total: Long
        get() = max(0L, messages) + max(0L, toolsMcp) + max(0L, system) + max(0L, rulesSkills) + max(0L, other)
}

/**
 * Immutable snapshot of cumulative and active-context usage for a single conversation.
 */
data class ConversationUsageSnapshot(
    val conversationId: String,
    val title: String,
    val model: String,
    val estimatedContextTokens: Long,
    val maxContextTokens: Long,
    val inputTokens: Long,
    val cacheReadTokens: Long,
    val outputTokens: Long,
    val thinkingTokens: Long,
    val responseTokens: Long,
    val generationCount: Int,
    val estimatedCostUsd: Double?,
    val updatedAtEpochMs: Long,
    val breakdown: ContextBreakdown? = null,
    val lastTurnCacheHitPct: Int? = null,
    val prevTurnCacheHitPct: Int? = null,
    val cacheDropReason: String = "",
    val burnRatePerCall: Long = 0L,
    val contextSource: String = ""
) {
    val billableTokens: Long
        get() = max(0L, inputTokens) + max(0L, outputTokens)

    val totalTokens: Long
        get() = max(0L, inputTokens) + max(0L, cacheReadTokens) + max(0L, outputTokens)

    val contextFillRatio: Float?
        get() = if (maxContextTokens > 0L && estimatedContextTokens >= 0L) {
            min(1f, max(0f, estimatedContextTokens.toFloat() / maxContextTokens.toFloat()))
        } else {
            null
        }

    val cacheDropDeltaPp: Int?
        get() = if (lastTurnCacheHitPct != null && prevTurnCacheHitPct != null &&
            (prevTurnCacheHitPct - lastTurnCacheHitPct) >= 15
        ) {
            prevTurnCacheHitPct - lastTurnCacheHitPct
        } else {
            null
        }

    val estimatedCallsLeft: Int?
        get() = if (maxContextTokens > estimatedContextTokens && burnRatePerCall > 0L) {
            ((maxContextTokens - estimatedContextTokens) / burnRatePerCall).toInt().coerceAtLeast(1)
        } else {
            null
        }
}

/**
 * Non-sensitive runtime telemetry counters for troubleshooting WebView RPC decoding.
 */
data class UsageDiagnostics(
    val rpcHits: Map<String, Int> = emptyMap(),
    val lastRpcPath: String = "",
    val lastContentType: String = "",
    val lastError: String = "",
    val openDataChannels: Int = 0,
    val dcTxMsgs: Int = 0,
    val dcRxMsgs: Int = 0,
    val quotaSummaryStatus: String = "",
    val genMetaStatus: String = "",
    val pcState: String = "",
    val wsClose: String = ""
)

/**
 * Top-level immutable usage HUD state rendered in Compose and synced with Preferences.
 */
data class UsageHudState(
    val activeConversationId: String = "",
    val conversations: Map<String, ConversationUsageSnapshot> = emptyMap(),
    val quotaBuckets: List<QuotaBucketSnapshot> = emptyList(),
    val lastQuotaUpdatedAtMs: Long = 0L,
    val lastTokenUpdatedAtMs: Long = 0L,
    val quotaRefreshInFlight: Boolean = false,
    val diagnostics: UsageDiagnostics = UsageDiagnostics()
) {
    val activeConversation: ConversationUsageSnapshot?
        get() = conversations[activeConversationId]
            ?: conversations.values.maxByOrNull { it.updatedAtEpochMs }
}

/**
 * One independently colored stat segment in the compact usage pill (e.g. "Ctx 33%", "5h 100%", "Wk 15%").
 */
data class CompactPillSegment(
    val text: String,
    val severity: String
)

/**
 * Display helpers for formatting token counts, quota percentages, and reset timers.
 */
object UsageStatsFormatter {
    fun classifyWindow(
        bucketId: String,
        windowStr: String,
        resetAtEpochMs: Long,
        nowMs: Long
    ): String {
        val combined = "${bucketId.lowercase()} ${windowStr.lowercase()}"
        if (combined.contains("week") || combined.contains("7d") || combined.contains("7_d") ||
            combined.contains("7-d") || combined.contains("p7d") || combined.contains("168h") ||
            combined.contains("168_h") || combined.contains("604800")
        ) {
            return "weekly"
        }
        if (combined.contains("5h") || combined.contains("5_h") || combined.contains("5-h") ||
            combined.contains("pt5h") || combined.contains("18000") ||
            combined.contains("five") || combined.contains("hour")
        ) {
            return "5h"
        }
        if (resetAtEpochMs > nowMs) {
            val remSec = (resetAtEpochMs - nowMs) / 1000L
            return if (remSec <= 6L * 3600L) "5h" else "weekly"
        }
        return "other"
    }

    private val VARIANT_SUFFIX_REGEX = Regex("\\s*\\([^()]*\\)\\s*$")

    private data class PoolGroupKey(
        val poolFamily: String,
        val windowKind: String,
        val roundedPct: Int,
        val resetMinute: Long
    )

    fun pickModelFamily(model: String): String {
        val m = model.lowercase()
        return when {
            m.contains("gemini") || m.contains("orchestrator") -> "gemini"
            m.contains("claude") -> "claude"
            m.contains("gpt") || m.contains("openai") || m.contains("oss") -> "gpt"
            else -> ""
        }
    }

    /**
     * Collapses redundant per-model fallback buckets (`source == "model_status"`) that share the
     * same model pool family, window kind, remaining %, and reset minute while keeping official
     * `summary` buckets intact.
     */
    fun collapseDisplayBuckets(buckets: List<QuotaBucketSnapshot>): List<QuotaBucketSnapshot> {
        val active = buckets.filter { !it.disabled }
        if (active.isEmpty()) return emptyList()

        val summaryBuckets = active.filter { it.source != "model_status" }
        val modelBuckets = active.filter { it.source == "model_status" }

        fun stripVariant(s: String): String =
            VARIANT_SUFFIX_REGEX.replace(s.trim(), "").trim().ifBlank { s.trim() }

        val collapsedModelBuckets = modelBuckets
            .groupBy { b ->
                val fam = pickModelFamily("${b.bucketId} ${b.displayName}")
                    .ifEmpty { stripVariant(b.displayName).lowercase() }
                val pct = (min(1.0, max(0.0, b.remainingFraction)) * 100.0).roundToInt()
                val resetMin = if (b.resetAtEpochMs > 0L) b.resetAtEpochMs / 60_000L else 0L
                PoolGroupKey(fam, b.windowKind, pct, resetMin)
            }
            .map { (key, group) ->
                val distinctBases = group.map { stripVariant(it.displayName) }.distinct()
                val label = if (distinctBases.size == 1) {
                    distinctBases[0]
                } else {
                    when (key.poolFamily) {
                        "gemini" -> "Gemini"
                        "claude" -> "Claude"
                        "gpt" -> "GPT-OSS"
                        else -> distinctBases[0]
                    }
                }
                val id = if (group.size == 1) {
                    group[0].bucketId
                } else {
                    "${key.poolFamily}_${key.windowKind}_${key.roundedPct}"
                }
                QuotaBucketSnapshot(
                    bucketId = id,
                    displayName = label,
                    windowKind = key.windowKind,
                    remainingFraction = group.minOf { it.remainingFraction },
                    resetAtEpochMs = group.filter { it.resetAtEpochMs > 0L }.minOfOrNull { it.resetAtEpochMs } ?: 0L,
                    disabled = false,
                    source = "model_status"
                )
            }

        return (summaryBuckets + collapsedModelBuckets).sortedWith(
            compareBy<QuotaBucketSnapshot> {
                when (it.windowKind) {
                    "5h" -> 0
                    "weekly" -> 1
                    else -> 2
                }
            }.thenBy { it.remainingFraction }.thenBy { it.displayName }
        )
    }

    fun pickPrimaryBuckets(
        buckets: List<QuotaBucketSnapshot>,
        activeModel: String
    ): Pair<QuotaBucketSnapshot?, QuotaBucketSnapshot?> {
        val activeOnly = buckets.filter { !it.disabled }
        if (activeOnly.isEmpty()) return null to null
        val fam = pickModelFamily(activeModel)

        fun pickFor(kind: String): QuotaBucketSnapshot? {
            val subset = activeOnly.filter { it.windowKind == kind }
            if (subset.isEmpty()) return null
            if (fam.isNotEmpty()) {
                val famMatches = subset.filter {
                    "${it.bucketId} ${it.displayName}".lowercase().contains(fam)
                }
                if (famMatches.isNotEmpty()) {
                    return famMatches.minByOrNull { it.remainingFraction }
                }
            }
            return subset.minByOrNull { it.remainingFraction }
        }

        val b5h = pickFor("5h")
        val bWk = pickFor("weekly")
        if (b5h == null && bWk == null) {
            val lowest = activeOnly.minByOrNull { it.remainingFraction }
            return lowest to null
        }
        return b5h to bWk
    }

    fun formatTokensCompact(tokens: Long): String {
        val v = max(0L, tokens)
        return when {
            v >= 1_000_000L -> String.format(Locale.US, "%.2fM", v / 1_000_000.0)
            v >= 100_000L -> "${(v / 1_000.0).roundToInt()}k"
            v >= 1_000L -> String.format(Locale.US, "%.1fk", v / 1_000.0)
            else -> v.toString()
        }
    }

    fun formatPct(fraction: Double): String {
        val clamped = min(1.0, max(0.0, fraction))
        return "${(clamped * 100.0).roundToInt()}%"
    }

    fun formatCountdown(resetAtEpochMs: Long, nowMs: Long): String {
        if (resetAtEpochMs <= 0L) return ""
        val remSec = (resetAtEpochMs - nowMs) / 1000L
        if (remSec <= 0L) return "now"
        val days = remSec / 86400L
        val hours = (remSec % 86400L) / 3600L
        val mins = (remSec % 3600L) / 60L
        return when {
            days > 0L -> "${days}d${hours}h"
            hours > 0L -> "${hours}h${String.format(Locale.US, "%02d", mins)}m"
            else -> "${max(1L, mins)}m"
        }
    }

    fun formatCacheHitPct(inputTokens: Long, cacheReadTokens: Long): Int? {
        val denom = max(0L, inputTokens) + max(0L, cacheReadTokens)
        if (denom <= 0L) return null
        return ((cacheReadTokens.toDouble() / denom.toDouble()) * 100.0).roundToInt()
    }

    @Suppress("UNUSED_PARAMETER")
    fun buildCompactPillSegments(state: UsageHudState, nowMs: Long): List<CompactPillSegment> {
        val active = state.activeConversation
        val (b5h, bWk) = pickPrimaryBuckets(state.quotaBuckets, active?.model ?: "")
        val segments = mutableListOf<CompactPillSegment>()

        if (active != null && (active.estimatedContextTokens > 0L || active.totalTokens > 0L)) {
            val ratio = active.contextFillRatio
            if (ratio != null) {
                val pct = (ratio * 100f).roundToInt()
                val sev = when {
                    pct >= 80 -> "danger"
                    pct >= 60 -> "warn"
                    else -> "ok"
                }
                segments += CompactPillSegment("Ctx $pct%", sev)
            } else {
                segments += CompactPillSegment(
                    "In ${formatTokensCompact(active.estimatedContextTokens.takeIf { it > 0 } ?: active.billableTokens)}",
                    "ok"
                )
            }
        }

        if (b5h != null) {
            val pct = (min(1.0, max(0.0, b5h.remainingFraction)) * 100.0).roundToInt()
            val sev = when {
                pct < 20 -> "danger"
                pct < 50 -> "warn"
                else -> "ok"
            }
            segments += CompactPillSegment("5h $pct%", sev)
        }

        if (bWk != null) {
            val pct = (min(1.0, max(0.0, bWk.remainingFraction)) * 100.0).roundToInt()
            val sev = when {
                pct < 20 -> "danger"
                pct < 50 -> "warn"
                else -> "ok"
            }
            segments += CompactPillSegment("Wk $pct%", sev)
        }

        return if (segments.isEmpty()) listOf(CompactPillSegment("Usage", "muted")) else segments
    }

    fun compactPillSegmentsToJson(segments: List<CompactPillSegment>): String {
        val arr = JSONArray()
        for (seg in segments) {
            val o = JSONObject()
            o.put("text", seg.text)
            o.put("severity", seg.severity)
            arr.put(o)
        }
        return arr.toString()
    }

    fun buildCompactPillLabelFromSegments(segments: List<CompactPillSegment>): Pair<String, String> {
        val rank = mapOf("muted" to 0, "ok" to 1, "warn" to 2, "danger" to 3)
        var severity = "muted"
        for (seg in segments) {
            if ((rank[seg.severity] ?: 0) > (rank[severity] ?: 0)) {
                severity = seg.severity
            }
        }
        return segments.joinToString(" · ") { it.text } to severity
    }

    fun buildCompactPillLabel(state: UsageHudState, nowMs: Long): Pair<String, String> {
        return buildCompactPillLabelFromSegments(buildCompactPillSegments(state, nowMs))
    }
}

/**
 * Pure Kotlin parser/merger and JSON cache serializer for WebView usage bridge events.
 */
object UsageStatsParser {
    private const val MAX_CACHED_CONVERSATIONS = 25
    private const val CACHE_SCHEMA_VERSION = 3
    private val UUID_REGEX =
        Regex("([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})")

    fun normalizeConversationId(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == "__active__") return trimmed
        val uuid = UUID_REGEX.find(trimmed)?.groupValues?.get(1)
        if (!uuid.isNullOrEmpty()) return uuid.lowercase()
        return trimmed
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .substringBefore('&')
            .trim()
    }

    fun isLiveGenMetaPayload(payloadJson: String): Boolean {
        if (payloadJson.isBlank()) return false
        return try {
            val obj = JSONObject(payloadJson)
            if (obj.optString("kind", "") != "conversation") return false
            if (obj.optBoolean("titleOnly", false)) return false
            val src = obj.optString("contextSource", "").trim()
            if (!src.equals("gen_meta", ignoreCase = true)) return false
            obj.optLong("estimatedContextTokens", 0L) > 0L
        } catch (_: Exception) {
            false
        }
    }

    fun mergeFromBridgeJson(
        current: UsageHudState,
        payloadJson: String,
        nowMs: Long = System.currentTimeMillis()
    ): UsageHudState {
        if (payloadJson.isBlank()) return current
        val obj = try {
            JSONObject(payloadJson)
        } catch (_: Exception) {
            return current
        }

        val kind = obj.optString("kind", "")
        var next = current

        val diagObj = obj.optJSONObject("diagnostics")
        if (diagObj != null) {
            next = next.copy(diagnostics = mergeDiagnostics(next.diagnostics, diagObj))
        }

        when (kind) {
            "route" -> {
                val cid = normalizeConversationId(obj.optString("conversationId", ""))
                val title = obj.optString("title", "").trim()
                val model = obj.optString("model", "").trim()
                if (cid.isNotEmpty()) {
                    val prev = next.conversations[cid]
                    val updated = if (prev == null) {
                        ConversationUsageSnapshot(
                            conversationId = cid,
                            title = title,
                            model = model,
                            estimatedContextTokens = 0L,
                            maxContextTokens = 0L,
                            inputTokens = 0L,
                            cacheReadTokens = 0L,
                            outputTokens = 0L,
                            thinkingTokens = 0L,
                            responseTokens = 0L,
                            generationCount = 0,
                            estimatedCostUsd = null,
                            updatedAtEpochMs = nowMs
                        )
                    } else {
                        prev.copy(
                            title = if (title.isNotEmpty() && !isGenericTitle(title)) title else prev.title,
                            model = if (model.isNotEmpty()) model else prev.model,
                            updatedAtEpochMs = nowMs
                        )
                    }
                    next = next.copy(
                        activeConversationId = cid,
                        conversations = putBoundedConversation(next.conversations, updated)
                    )
                }
            }

            "quota" -> {
                val arr = obj.optJSONArray("buckets")
                val incomingSource = obj.optString("source", "summary").ifBlank { "summary" }
                val parsed = mutableListOf<QuotaBucketSnapshot>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val b = arr.optJSONObject(i) ?: continue
                        val bucketId = b.optString("bucketId", "").trim()
                        val displayName = b.optString("displayName", bucketId).ifBlank { bucketId }
                        val frac = b.optDouble("remainingFraction", Double.NaN)
                        if (frac.isNaN()) continue
                        val resetMs = b.optLong("resetAtEpochMs", 0L)
                        val winRaw = b.optString("window", "")
                        val winKind = UsageStatsFormatter.classifyWindow(bucketId, winRaw, resetMs, nowMs)
                        val disabled = b.optBoolean("disabled", false)
                        parsed.add(
                            QuotaBucketSnapshot(
                                bucketId = bucketId.ifBlank { "${winKind}_$i" },
                                displayName = displayName,
                                windowKind = winKind,
                                remainingFraction = min(1.0, max(0.0, frac)),
                                resetAtEpochMs = resetMs,
                                disabled = disabled,
                                source = incomingSource
                            )
                        )
                    }
                }
                if (parsed.isNotEmpty()) {
                    val hasAuthoritativeSummary = next.quotaBuckets.any { it.source == "summary" && !it.disabled }
                    val keepExisting = incomingSource == "model_status" && hasAuthoritativeSummary
                    next = if (keepExisting) {
                        next.copy(quotaRefreshInFlight = false)
                    } else {
                        next.copy(
                            quotaBuckets = parsed,
                            lastQuotaUpdatedAtMs = nowMs,
                            quotaRefreshInFlight = false
                        )
                    }
                } else if (obj.has("refreshInFlight")) {
                    next = next.copy(quotaRefreshInFlight = obj.optBoolean("refreshInFlight", false))
                }
            }

            "conversation" -> {
                val normalizedActiveId = normalizeConversationId(next.activeConversationId)
                val cid = normalizeConversationId(
                    obj.optString("conversationId", "")
                        .ifBlank { normalizedActiveId }
                        .ifBlank { "__active__" }
                )
                val prev = next.conversations[cid]
                val incomingTitle = obj.optString("title", "").trim()
                val incomingModel = obj.optString("model", "").trim()
                val titleOnly = obj.optBoolean("titleOnly", false)
                val setActive = obj.optBoolean("setActive", true)
                val hasTokenFields = obj.has("estimatedContextTokens") ||
                    obj.has("inputTokens") ||
                    obj.has("cacheReadTokens") ||
                    obj.has("outputTokens")

                if (titleOnly && !hasTokenFields && prev == null && cid != normalizedActiveId) {
                    return next
                }

                val incomingEstCtx = if (!titleOnly && obj.has("estimatedContextTokens") && !obj.isNull("estimatedContextTokens")) {
                    max(0L, obj.optLong("estimatedContextTokens", 0L))
                } else {
                    0L
                }
                val rawCtxSource = if (!titleOnly) obj.optString("contextSource", "").trim().lowercase() else ""
                val incomingCtxSource = if (rawCtxSource == "compacted" || rawCtxSource == "compact_est") "" else rawCtxSource
                val incomingGenCount = if (!titleOnly && obj.has("generationCount")) {
                    max(0, obj.optInt("generationCount", 0))
                } else {
                    0
                }

                val isStaleCwuRevert = !titleOnly &&
                    prev != null &&
                    prev.estimatedContextTokens > 0L &&
                    incomingEstCtx > prev.estimatedContextTokens &&
                    (
                        (incomingCtxSource == "cwu" &&
                            (prev.contextSource == "gen_meta" || prev.cacheDropReason.equals("post-compact", ignoreCase = true)) &&
                            (incomingGenCount == 0 ||
                                incomingGenCount <= prev.generationCount ||
                                incomingEstCtx > (prev.estimatedContextTokens * 1.35).toLong())) ||
                        (incomingCtxSource.isEmpty() &&
                            prev.cacheDropReason.equals("post-compact", ignoreCase = true) &&
                            !obj.has("lastTurnCacheHitPct") &&
                            incomingEstCtx > (prev.estimatedContextTokens * 1.35).toLong() &&
                            (incomingGenCount == 0 || incomingGenCount <= prev.generationCount))
                    )

                val estCtx = when {
                    titleOnly -> prev?.estimatedContextTokens ?: 0L
                    isStaleCwuRevert -> prev!!.estimatedContextTokens
                    else -> pickMaxOrIncoming(obj, "estimatedContextTokens", prev?.estimatedContextTokens ?: 0L, preferIncomingIfPositive = true)
                }
                val resolvedCtxSource = when {
                    titleOnly || isStaleCwuRevert -> prev?.contextSource ?: ""
                    incomingEstCtx > 0L && incomingCtxSource.isNotEmpty() -> incomingCtxSource
                    else -> prev?.contextSource ?: ""
                }
                val maxCtx = if (titleOnly) {
                    prev?.maxContextTokens ?: 0L
                } else {
                    pickMaxOrIncoming(obj, "maxContextTokens", prev?.maxContextTokens ?: 0L, preferIncomingIfPositive = true)
                }

                val cumulativeMode = obj.optBoolean("cumulative", true)
                val inTok = if (titleOnly) prev?.inputTokens ?: 0L else mergeCounter(obj, "inputTokens", prev?.inputTokens ?: 0L, cumulativeMode)
                val cacheTok = if (titleOnly) prev?.cacheReadTokens ?: 0L else mergeCounter(obj, "cacheReadTokens", prev?.cacheReadTokens ?: 0L, cumulativeMode)
                val outTok = if (titleOnly) prev?.outputTokens ?: 0L else mergeCounter(obj, "outputTokens", prev?.outputTokens ?: 0L, cumulativeMode)
                val thinkTok = if (titleOnly) prev?.thinkingTokens ?: 0L else mergeCounter(obj, "thinkingTokens", prev?.thinkingTokens ?: 0L, cumulativeMode)
                val respTok = if (titleOnly) prev?.responseTokens ?: 0L else mergeCounter(obj, "responseTokens", prev?.responseTokens ?: 0L, cumulativeMode)
                val calls = if (!titleOnly && obj.has("generationCount") && obj.optInt("generationCount", 0) > 0) {
                    val v = obj.optInt("generationCount", 0)
                    if (cumulativeMode) max(prev?.generationCount ?: 0, v) else (prev?.generationCount ?: 0) + v
                } else {
                    prev?.generationCount ?: 0
                }
                val costUsd = if (!titleOnly && obj.has("estimatedCostUsd") && !obj.isNull("estimatedCostUsd")) {
                    val v = obj.optDouble("estimatedCostUsd", Double.NaN)
                    if (v.isNaN()) prev?.estimatedCostUsd else v
                } else {
                    prev?.estimatedCostUsd
                }
                val incomingBreakdown = if (!titleOnly && !isStaleCwuRevert) parseBreakdownJson(obj.optJSONObject("breakdown")) else null
                val breakdown = incomingBreakdown ?: prev?.breakdown
                val lastTurnCache = if (!titleOnly && obj.has("lastTurnCacheHitPct") && !obj.isNull("lastTurnCacheHitPct")) {
                    obj.optInt("lastTurnCacheHitPct", -1).takeIf { it in 0..100 }
                } else {
                    prev?.lastTurnCacheHitPct
                }
                val prevTurnCache = if (!titleOnly && obj.has("prevTurnCacheHitPct") && !obj.isNull("prevTurnCacheHitPct")) {
                    obj.optInt("prevTurnCacheHitPct", -1).takeIf { it in 0..100 }
                } else {
                    prev?.prevTurnCacheHitPct
                }
                val dropReason = if (!titleOnly && obj.has("lastTurnCacheHitPct") && !obj.isNull("lastTurnCacheHitPct")) {
                    obj.optString("cacheDropReason", "").trim()
                } else {
                    prev?.cacheDropReason ?: ""
                }
                val burnRate = if (!titleOnly && obj.has("burnRatePerCall") && obj.optLong("burnRatePerCall", 0L) > 0L) {
                    obj.optLong("burnRatePerCall", 0L)
                } else {
                    prev?.burnRatePerCall ?: 0L
                }

                val updated = ConversationUsageSnapshot(
                    conversationId = cid,
                    title = when {
                        incomingTitle.isNotEmpty() && !isGenericTitle(incomingTitle) -> incomingTitle
                        prev != null && prev.title.isNotEmpty() -> prev.title
                        else -> if (cid == "__active__") "Active Session" else cid.take(8)
                    },
                    model = incomingModel.ifBlank { prev?.model ?: "" },
                    estimatedContextTokens = estCtx,
                    maxContextTokens = maxCtx,
                    inputTokens = inTok,
                    cacheReadTokens = cacheTok,
                    outputTokens = outTok,
                    thinkingTokens = thinkTok,
                    responseTokens = respTok,
                    generationCount = calls,
                    estimatedCostUsd = costUsd,
                    updatedAtEpochMs = prev?.updatedAtEpochMs ?: nowMs,
                    breakdown = breakdown,
                    lastTurnCacheHitPct = lastTurnCache,
                    prevTurnCacheHitPct = prevTurnCache,
                    cacheDropReason = dropReason,
                    burnRatePerCall = burnRate,
                    contextSource = resolvedCtxSource
                ).let { if (!titleOnly || hasTokenFields) it.copy(updatedAtEpochMs = nowMs) else it }
                val updatedMap = putBoundedConversation(next.conversations, updated)
                val resolvedActiveId = if (setActive && cid != "__active__") {
                    cid
                } else {
                    normalizedActiveId.ifBlank { if (setActive) cid else "" }
                }
                next = next.copy(
                    activeConversationId = resolvedActiveId,
                    conversations = updatedMap,
                    lastTokenUpdatedAtMs = if (!titleOnly || hasTokenFields) nowMs else next.lastTokenUpdatedAtMs
                )
            }

            "quota_status" -> {
                next = next.copy(quotaRefreshInFlight = obj.optBoolean("inFlight", false))
            }
        }

        return next
    }

    fun extractCompactTriggeredConvId(payloadJson: String, fallbackConvId: String): String? {
        if (payloadJson.isBlank() || !payloadJson.contains("compact_triggered")) return null
        return try {
            val obj = JSONObject(payloadJson)
            if (obj.optString("kind", "") != "compact_triggered") return null
            val cid = normalizeConversationId(obj.optString("conversationId", "").ifBlank { fallbackConvId })
            cid.takeIf { it.isNotBlank() && it != "__active__" }
        } catch (_: Exception) {
            null
        }
    }

    fun toCacheJson(state: UsageHudState): String {
        val root = JSONObject()
        root.put("schemaVersion", CACHE_SCHEMA_VERSION)
        root.put("activeConversationId", state.activeConversationId)
        root.put("lastQuotaUpdatedAtMs", state.lastQuotaUpdatedAtMs)
        root.put("lastTokenUpdatedAtMs", state.lastTokenUpdatedAtMs)

        val bucketsArr = JSONArray()
        for (b in state.quotaBuckets) {
            val bo = JSONObject()
            bo.put("bucketId", b.bucketId)
            bo.put("displayName", b.displayName)
            bo.put("windowKind", b.windowKind)
            bo.put("remainingFraction", b.remainingFraction)
            bo.put("resetAtEpochMs", b.resetAtEpochMs)
            bo.put("disabled", b.disabled)
            bo.put("source", b.source)
            bucketsArr.put(bo)
        }
        root.put("quotaBuckets", bucketsArr)

        val convArr = JSONArray()
        val sorted = state.conversations.values
            .sortedByDescending { it.updatedAtEpochMs }
            .take(MAX_CACHED_CONVERSATIONS)
        for (c in sorted) {
            val co = JSONObject()
            co.put("conversationId", c.conversationId)
            co.put("title", c.title)
            co.put("model", c.model)
            co.put("estimatedContextTokens", c.estimatedContextTokens)
            co.put("maxContextTokens", c.maxContextTokens)
            co.put("inputTokens", c.inputTokens)
            co.put("cacheReadTokens", c.cacheReadTokens)
            co.put("outputTokens", c.outputTokens)
            co.put("thinkingTokens", c.thinkingTokens)
            co.put("responseTokens", c.responseTokens)
            co.put("generationCount", c.generationCount)
            if (c.estimatedCostUsd != null && c.estimatedCostUsd.isFinite()) {
                co.put("estimatedCostUsd", c.estimatedCostUsd)
            }
            if (c.breakdown != null && c.breakdown.total > 0L) {
                val bo = JSONObject()
                bo.put("messages", c.breakdown.messages)
                bo.put("toolsMcp", c.breakdown.toolsMcp)
                bo.put("system", c.breakdown.system)
                bo.put("rulesSkills", c.breakdown.rulesSkills)
                bo.put("other", c.breakdown.other)
                co.put("breakdown", bo)
            }
            if (c.lastTurnCacheHitPct != null) {
                co.put("lastTurnCacheHitPct", c.lastTurnCacheHitPct)
            }
            if (c.prevTurnCacheHitPct != null) {
                co.put("prevTurnCacheHitPct", c.prevTurnCacheHitPct)
            }
            if (c.cacheDropReason.isNotEmpty()) {
                co.put("cacheDropReason", c.cacheDropReason)
            }
            if (c.burnRatePerCall > 0L) {
                co.put("burnRatePerCall", c.burnRatePerCall)
            }
            if (c.contextSource.isNotEmpty()) {
                co.put("contextSource", c.contextSource)
            }
            co.put("updatedAtEpochMs", c.updatedAtEpochMs)
            convArr.put(co)
        }
        root.put("conversations", convArr)
        return root.toString()
    }

    fun fromCacheJson(raw: String?): UsageHudState {
        if (raw.isNullOrBlank()) return UsageHudState()
        return try {
            val root = JSONObject(raw)
            if (root.optInt("schemaVersion", 1) < CACHE_SCHEMA_VERSION) {
                return UsageHudState()
            }
            val buckets = mutableListOf<QuotaBucketSnapshot>()
            val bArr = root.optJSONArray("quotaBuckets")
            if (bArr != null) {
                for (i in 0 until bArr.length()) {
                    val b = bArr.optJSONObject(i) ?: continue
                    buckets.add(
                        QuotaBucketSnapshot(
                            bucketId = b.optString("bucketId", "b_$i"),
                            displayName = b.optString("displayName", "Quota"),
                            windowKind = b.optString("windowKind", "other"),
                            remainingFraction = b.optDouble("remainingFraction", 0.0),
                            resetAtEpochMs = b.optLong("resetAtEpochMs", 0L),
                            disabled = b.optBoolean("disabled", false),
                            source = b.optString("source", "summary")
                        )
                    )
                }
            }
            val convs = linkedMapOf<String, ConversationUsageSnapshot>()
            val cArr = root.optJSONArray("conversations")
            if (cArr != null) {
                for (i in 0 until cArr.length()) {
                    val c = cArr.optJSONObject(i) ?: continue
                    val cid = normalizeConversationId(c.optString("conversationId", ""))
                    if (cid.isEmpty()) continue
                    val costVal = if (c.has("estimatedCostUsd") && !c.isNull("estimatedCostUsd")) {
                        c.optDouble("estimatedCostUsd", Double.NaN).takeIf { !it.isNaN() }
                    } else {
                        null
                    }
                    convs[cid] = ConversationUsageSnapshot(
                        conversationId = cid,
                        title = c.optString("title", cid.take(8)),
                        model = c.optString("model", ""),
                        estimatedContextTokens = c.optLong("estimatedContextTokens", 0L),
                        maxContextTokens = c.optLong("maxContextTokens", 0L),
                        inputTokens = c.optLong("inputTokens", 0L),
                        cacheReadTokens = c.optLong("cacheReadTokens", 0L),
                        outputTokens = c.optLong("outputTokens", 0L),
                        thinkingTokens = c.optLong("thinkingTokens", 0L),
                        responseTokens = c.optLong("responseTokens", 0L),
                        generationCount = c.optInt("generationCount", 0),
                        estimatedCostUsd = costVal,
                        updatedAtEpochMs = c.optLong("updatedAtEpochMs", 0L),
                        breakdown = parseBreakdownJson(c.optJSONObject("breakdown")),
                        lastTurnCacheHitPct = if (c.has("lastTurnCacheHitPct") && !c.isNull("lastTurnCacheHitPct")) {
                            c.optInt("lastTurnCacheHitPct", -1).takeIf { it in 0..100 }
                        } else {
                            null
                        },
                        prevTurnCacheHitPct = if (c.has("prevTurnCacheHitPct") && !c.isNull("prevTurnCacheHitPct")) {
                            c.optInt("prevTurnCacheHitPct", -1).takeIf { it in 0..100 }
                        } else {
                            null
                        },
                        cacheDropReason = c.optString("cacheDropReason", ""),
                        burnRatePerCall = max(0L, c.optLong("burnRatePerCall", 0L)),
                        contextSource = c.optString("contextSource", "").let { src ->
                            if (src.equals("compacted", ignoreCase = true) || src.equals("compact_est", ignoreCase = true)) "" else src
                        }
                    )
                }
            }
            UsageHudState(
                activeConversationId = normalizeConversationId(root.optString("activeConversationId", "")),
                conversations = convs,
                quotaBuckets = buckets,
                lastQuotaUpdatedAtMs = root.optLong("lastQuotaUpdatedAtMs", 0L),
                lastTokenUpdatedAtMs = root.optLong("lastTokenUpdatedAtMs", 0L)
            )
        } catch (_: Exception) {
            UsageHudState()
        }
    }

    private fun parseBreakdownJson(obj: JSONObject?): ContextBreakdown? {
        if (obj == null) return null
        val bd = ContextBreakdown(
            messages = max(0L, obj.optLong("messages", 0L)),
            toolsMcp = max(0L, obj.optLong("toolsMcp", 0L)),
            system = max(0L, obj.optLong("system", 0L)),
            rulesSkills = max(0L, obj.optLong("rulesSkills", 0L)),
            other = max(0L, obj.optLong("other", 0L))
        )
        return if (bd.total > 0L) bd else null
    }

    private fun mergeDiagnostics(prev: UsageDiagnostics, obj: JSONObject): UsageDiagnostics {
        val mergedHits = prev.rpcHits.toMutableMap()
        val hitsObj = obj.optJSONObject("rpcHits")
        if (hitsObj != null) {
            val keys = hitsObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                mergedHits[k] = hitsObj.optInt(k, mergedHits[k] ?: 0)
            }
        }
        return UsageDiagnostics(
            rpcHits = mergedHits,
            lastRpcPath = obj.optString("lastRpcPath", prev.lastRpcPath),
            lastContentType = obj.optString("lastContentType", prev.lastContentType),
            lastError = obj.optString("lastError", prev.lastError),
            openDataChannels = if (obj.has("openDataChannels")) {
                obj.optInt("openDataChannels", prev.openDataChannels)
            } else {
                prev.openDataChannels
            },
            dcTxMsgs = if (obj.has("dcTxMsgs")) {
                obj.optInt("dcTxMsgs", prev.dcTxMsgs)
            } else {
                prev.dcTxMsgs
            },
            dcRxMsgs = if (obj.has("dcRxMsgs")) {
                obj.optInt("dcRxMsgs", prev.dcRxMsgs)
            } else {
                prev.dcRxMsgs
            },
            quotaSummaryStatus = obj.optString("quotaSummaryStatus", "").ifBlank { prev.quotaSummaryStatus },
            genMetaStatus = obj.optString("genMetaStatus", "").ifBlank { prev.genMetaStatus },
            pcState = obj.optString("pcState", "").ifBlank { prev.pcState },
            wsClose = obj.optString("wsClose", "").ifBlank { prev.wsClose }
        )
    }

    private fun mergeCounter(
        obj: JSONObject,
        key: String,
        prevVal: Long,
        cumulative: Boolean
    ): Long {
        if (!obj.has(key) || obj.isNull(key)) return prevVal
        val v = max(0L, obj.optLong(key, 0L))
        return if (cumulative) max(prevVal, v) else prevVal + v
    }

    private fun pickMaxOrIncoming(
        obj: JSONObject,
        key: String,
        prevVal: Long,
        preferIncomingIfPositive: Boolean
    ): Long {
        if (!obj.has(key) || obj.isNull(key)) return prevVal
        val v = max(0L, obj.optLong(key, 0L))
        return if (preferIncomingIfPositive && v > 0L) v else prevVal
    }

    private fun putBoundedConversation(
        existing: Map<String, ConversationUsageSnapshot>,
        item: ConversationUsageSnapshot
    ): Map<String, ConversationUsageSnapshot> {
        val mutable = existing.toMutableMap()
        mutable[item.conversationId] = item
        if (mutable.size <= MAX_CACHED_CONVERSATIONS) return mutable
        return mutable.values
            .sortedByDescending { it.updatedAtEpochMs }
            .take(MAX_CACHED_CONVERSATIONS)
            .associateBy { it.conversationId }
    }

    private fun isGenericTitle(t: String): Boolean {
        val low = t.lowercase()
        return low == "antigravity" || low == "google antigravity" || low == "remote control"
    }
}

/**
 * Per-conversation lock entry preventing repeat auto-compaction until real reduced context arrives.
 */
data class CompactLedgerEntry(
    val conversationId: String,
    val triggeredAtMs: Long,
    val generationCountAtTrigger: Int,
    val contextTokensAtTrigger: Long
)

/**
 * Pure Kotlin gating policy and persistent ledger helper for in-app WebView auto-compaction.
 */
object AutoCompactPolicy {
    private const val MAX_LEDGER_ENTRIES = 100
    val PRESET_THRESHOLDS: List<Long> = listOf(250_000L, 300_000L, 350_000L, 400_000L)

    fun shouldTrigger(
        enabled: Boolean,
        active: ConversationUsageSnapshot?,
        thresholdTokens: Long,
        ledger: Map<String, CompactLedgerEntry>,
        hasLiveContext: Boolean = true
    ): Boolean {
        if (!enabled || !hasLiveContext || active == null) return false
        if (!active.contextSource.equals("gen_meta", ignoreCase = true)) return false
        val cid = UsageStatsParser.normalizeConversationId(active.conversationId)
        if (cid.isBlank() || cid == "__active__") return false
        if (cid in ledger) return false
        if (thresholdTokens <= 0L || active.estimatedContextTokens < thresholdTokens) return false
        return true
    }

    fun recordCompacted(
        ledger: Map<String, CompactLedgerEntry>,
        conversationId: String,
        nowMs: Long,
        generationCount: Int,
        contextTokens: Long
    ): Map<String, CompactLedgerEntry> {
        val cid = UsageStatsParser.normalizeConversationId(conversationId)
        if (cid.isBlank() || cid == "__active__") return ledger
        val prev = ledger[cid]
        val entry = CompactLedgerEntry(
            conversationId = cid,
            triggeredAtMs = max(prev?.triggeredAtMs ?: 0L, max(0L, nowMs)),
            generationCountAtTrigger = max(prev?.generationCountAtTrigger ?: 0, max(0, generationCount)),
            contextTokensAtTrigger = if (contextTokens > 0L) {
                contextTokens
            } else {
                prev?.contextTokensAtTrigger ?: 0L
            }
        )
        val next = LinkedHashMap<String, CompactLedgerEntry>(ledger.size + 1)
        next.putAll(ledger)
        next[cid] = entry
        if (next.size <= MAX_LEDGER_ENTRIES) return next
        return next.values
            .sortedByDescending { it.triggeredAtMs }
            .take(MAX_LEDGER_ENTRIES)
            .associateBy { it.conversationId }
    }

    fun reconcileLedger(
        ledger: Map<String, CompactLedgerEntry>,
        conversations: Map<String, ConversationUsageSnapshot>,
        thresholdTokens: Long,
        nowMs: Long
    ): Map<String, CompactLedgerEntry> {
        if (ledger.isEmpty() || conversations.isEmpty()) return ledger
        var changed = false
        val next = LinkedHashMap<String, CompactLedgerEntry>(ledger.size)
        val rearmCeiling = if (thresholdTokens > 0L) (thresholdTokens * 0.85).toLong() else 255_000L
        for ((cid, entry) in ledger) {
            val snap = conversations[cid]
            if (snap == null ||
                snap.estimatedContextTokens <= 0L ||
                !snap.contextSource.equals("gen_meta", ignoreCase = true)
            ) {
                next[cid] = entry
                continue
            }
            val ctx = snap.estimatedContextTokens
            val settled = entry.triggeredAtMs <= 0L || (nowMs - entry.triggeredAtMs) >= 5_000L
            val belowThreshold = ctx < rearmCeiling
            val lowBaseline = entry.contextTokensAtTrigger in 1L until rearmCeiling
            val droppedFromBaseline = entry.contextTokensAtTrigger <= 0L ||
                lowBaseline ||
                ctx < (entry.contextTokensAtTrigger * 0.70).toLong()
            val regrownFromLowBaseline = lowBaseline && thresholdTokens > 0L && ctx >= thresholdTokens

            if (settled && ((belowThreshold && droppedFromBaseline) || regrownFromLowBaseline)) {
                changed = true
                continue
            }
            if (entry.contextTokensAtTrigger <= 0L && thresholdTokens > 0L && ctx >= thresholdTokens) {
                changed = true
                next[cid] = entry.copy(
                    generationCountAtTrigger = max(entry.generationCountAtTrigger, snap.generationCount),
                    contextTokensAtTrigger = ctx
                )
            } else {
                next[cid] = entry
            }
        }
        return if (changed) next else ledger
    }

    fun encodeLedgerJson(ledger: Map<String, CompactLedgerEntry>): String {
        val arr = JSONArray()
        for (e in ledger.values.sortedByDescending { it.triggeredAtMs }.take(MAX_LEDGER_ENTRIES)) {
            val o = JSONObject()
            o.put("cid", e.conversationId)
            o.put("atMs", e.triggeredAtMs)
            o.put("gen", e.generationCountAtTrigger)
            o.put("ctx", e.contextTokensAtTrigger)
            arr.put(o)
        }
        return arr.toString()
    }

    fun decodeLedgerJson(raw: String?): Map<String, CompactLedgerEntry> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val arr = JSONArray(raw)
            val out = LinkedHashMap<String, CompactLedgerEntry>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val cid = UsageStatsParser.normalizeConversationId(o.optString("cid", ""))
                if (cid.isBlank() || cid == "__active__") continue
                out[cid] = CompactLedgerEntry(
                    conversationId = cid,
                    triggeredAtMs = max(0L, o.optLong("atMs", 0L)),
                    generationCountAtTrigger = max(0, o.optInt("gen", 0)),
                    contextTokensAtTrigger = max(0L, o.optLong("ctx", 0L))
                )
                if (out.size >= MAX_LEDGER_ENTRIES) break
            }
            out
        } catch (_: Exception) {
            emptyMap()
        }
    }
}
