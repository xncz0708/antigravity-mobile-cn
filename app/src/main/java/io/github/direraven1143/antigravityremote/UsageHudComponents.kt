package io.github.direraven1143.antigravityremote

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val HudEmerald = Color(0xFF10B981)
private val HudAmber = Color(0xFFF59E0B)
private val HudDanger = Color(0xFFEF4444)

private fun quotaFractionColor(fraction: Double, fallback: Color): Color {
    val pct = fraction * 100.0
    return when {
        pct < 20.0 -> HudDanger
        pct < 50.0 -> HudAmber
        pct >= 50.0 -> HudEmerald
        else -> fallback
    }
}

private fun contextRatioColor(ratio: Float?): Color {
    if (ratio == null) return HudEmerald
    val pct = ratio * 100f
    return when {
        pct >= 80f -> HudDanger
        pct >= 60f -> HudAmber
        else -> HudEmerald
    }
}

private fun severityLabel(remainingMs: Long): String {
    if (remainingMs < 60_000L) return "just now"
    val mins = remainingMs / 60_000L
    if (mins < 60L) return "${mins}m ago"
    val hours = mins / 60L
    return "${hours}h ago"
}

@Composable
fun UsageHudStrip(
    state: UsageHudState,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val active = state.activeConversation
    val (primary5h, primaryWk) = remember(state.quotaBuckets, active?.model) {
        UsageStatsFormatter.pickPrimaryBuckets(state.quotaBuckets, active?.model ?: "")
    }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(primary5h != null || primaryWk != null) {
        if (primary5h != null || primaryWk != null) {
            while (true) {
                delay(60_000L)
                nowMs = System.currentTimeMillis()
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetails),
        color = cs.surface
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: Current conversation context fill / token counter
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    val ratio = active?.contextFillRatio
                    val ctxColor = if (active == null || (active.estimatedContextTokens <= 0L && active.totalTokens <= 0L)) {
                        cs.onSurfaceVariant.copy(alpha = 0.6f)
                    } else {
                        contextRatioColor(ratio)
                    }
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(ctxColor, CircleShape)
                    )
                    val ctxText = when {
                        active == null -> "Ctx --"
                        ratio != null -> {
                            val pct = (ratio * 100f).roundToInt()
                            "Ctx $pct% · ${UsageStatsFormatter.formatTokensCompact(active.estimatedContextTokens)}"
                        }
                        active.estimatedContextTokens > 0L ->
                            "Ctx ${UsageStatsFormatter.formatTokensCompact(active.estimatedContextTokens)}"
                        active.totalTokens > 0L ->
                            "Tok ${UsageStatsFormatter.formatTokensCompact(active.billableTokens)}"
                        else -> "Ctx --"
                    }
                    val hasCtxData = active != null && (active.estimatedContextTokens > 0L || active.totalTokens > 0L)
                    val ctxTextColor = when {
                        !hasCtxData -> cs.onSurfaceVariant
                        ratio != null && ratio >= 0.60f -> ctxColor
                        else -> cs.onSurface
                    }
                    Text(
                        text = ctxText,
                        fontSize = 11.sp,
                        fontWeight = if (ratio != null && ratio >= 0.60f) FontWeight.SemiBold else FontWeight.Medium,
                        fontFamily = FontFamily.Monospace,
                        color = ctxTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Right: 5h and Weekly quota chips + expand icon
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val q5Text = if (primary5h != null) {
                        val cd = UsageStatsFormatter.formatCountdown(primary5h.resetAtEpochMs, nowMs)
                        val pctStr = UsageStatsFormatter.formatPct(primary5h.remainingFraction)
                        if (cd.isNotEmpty()) "5h $pctStr ($cd)" else "5h $pctStr"
                    } else {
                        "5h --"
                    }
                    val q5Color = if (primary5h != null) {
                        quotaFractionColor(primary5h.remainingFraction, cs.onSurface)
                    } else {
                        cs.onSurfaceVariant
                    }
                    Text(
                        text = q5Text,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        color = q5Color,
                        maxLines = 1
                    )

                    val qWkText = if (primaryWk != null) {
                        val cd = UsageStatsFormatter.formatCountdown(primaryWk.resetAtEpochMs, nowMs)
                        val pctStr = UsageStatsFormatter.formatPct(primaryWk.remainingFraction)
                        if (cd.isNotEmpty()) "Wk $pctStr ($cd)" else "Wk $pctStr"
                    } else {
                        "Wk --"
                    }
                    val qWkColor = if (primaryWk != null) {
                        quotaFractionColor(primaryWk.remainingFraction, cs.onSurface)
                    } else {
                        cs.onSurfaceVariant
                    }
                    Text(
                        text = qWkText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        color = qWkColor,
                        maxLines = 1
                    )

                    Icon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = "Open Usage Details",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = cs.outline.copy(alpha = 0.45f))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsageDetailsBottomSheet(
    state: UsageHudState,
    showUsageHud: Boolean,
    autoCompactEnabled: Boolean,
    autoCompactThresholdTokens: Long,
    isActiveConvCompactedPending: Boolean = false,
    onDismiss: () -> Unit,
    onRefreshQuota: () -> Unit,
    onCompactChat: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onToggleHudVisible: (Boolean) -> Unit,
    onToggleAutoCompact: (Boolean) -> Unit,
    onSelectAutoCompactThreshold: (Long) -> Unit,
    onCopyDiagnostics: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surface,
        contentColor = cs.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Usage & Quota",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                    val syncedLabel = when {
                        state.quotaRefreshInFlight -> "Refreshing quota..."
                        state.lastQuotaUpdatedAtMs > 0L ->
                            "Quota updated ${severityLabel(max(0L, nowMs - state.lastQuotaUpdatedAtMs))}"
                        state.lastTokenUpdatedAtMs > 0L ->
                            "Chat telemetry active (${severityLabel(max(0L, nowMs - state.lastTokenUpdatedAtMs))})"
                        else -> "Awaiting live RPC telemetry"
                    }
                    Text(
                        text = syncedLabel,
                        fontSize = 11.sp,
                        color = cs.onSurfaceVariant
                    )
                }

                IconButton(onClick = onRefreshQuota) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh Quota Now",
                        tint = cs.primary
                    )
                }
            }

            // 1. Global Quotas Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surfaceVariant.copy(alpha = 0.65f)),
                border = BorderStroke(0.5.dp, cs.outline.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "GLOBAL LIMITS (5H & WEEKLY)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurfaceVariant
                    )
                    val visibleBuckets = remember(state.quotaBuckets) {
                        UsageStatsFormatter.collapseDisplayBuckets(state.quotaBuckets)
                    }

                    if (visibleBuckets.isEmpty()) {
                        Text(
                            text = "No quota snapshot captured yet. Tap Refresh above or open Settings -> Models once in WebView to seed 5h & weekly buckets.",
                            fontSize = 12.sp,
                            color = cs.onSurfaceVariant
                        )
                    } else {
                        for (bucket in visibleBuckets) {
                            val pct = (min(1.0, max(0.0, bucket.remainingFraction)) * 100.0).roundToInt()
                            val barColor = quotaFractionColor(bucket.remainingFraction, cs.primary)
                            val countdown = UsageStatsFormatter.formatCountdown(bucket.resetAtEpochMs, nowMs)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = barColor.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = bucket.windowKind.uppercase(),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = barColor,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                        Text(
                                            text = bucket.displayName,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = if (countdown.isNotEmpty()) "$pct% · ${countdown}" else "$pct%",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = barColor
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { min(1f, max(0f, bucket.remainingFraction.toFloat())) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = barColor,
                                    trackColor = cs.surface
                                )
                            }
                        }
                    }
                }
            }

            // 2. Current Conversation Card
            val active = state.activeConversation
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surfaceVariant.copy(alpha = 0.65f)),
                border = BorderStroke(0.5.dp, cs.outline.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CURRENT CONVERSATION",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurfaceVariant
                            )
                            Text(
                                text = active?.title?.ifBlank { active.conversationId.take(8) } ?: "No active chat",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (active != null && active.model.isNotEmpty()) {
                                Text(
                                    text = active.model,
                                    fontSize = 11.sp,
                                    color = cs.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (active != null) {
                            AssistChip(
                                onClick = onCompactChat,
                                label = { Text("/compact", fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Compress,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = cs.surface,
                                    labelColor = cs.primary
                                )
                            )
                        }
                    }

                    if (active == null) {
                        Text(
                            text = "Open a conversation and send or receive a turn to populate context fill and token breakdown.",
                            fontSize = 12.sp,
                            color = cs.onSurfaceVariant
                        )
                    } else {
                        val ratio = active.contextFillRatio
                        if (ratio != null) {
                            val barColor = contextRatioColor(ratio)
                            val pct = (ratio * 100f).roundToInt()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Context Window",
                                    fontSize = 11.sp,
                                    color = cs.onSurfaceVariant
                                )
                                Text(
                                    text = "${UsageStatsFormatter.formatTokensCompact(active.estimatedContextTokens)} / ${UsageStatsFormatter.formatTokensCompact(active.maxContextTokens)} ($pct%)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = barColor
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = barColor,
                                trackColor = cs.surface
                            )

                            val callsLeft = active.estimatedCallsLeft
                            if (callsLeft != null && active.burnRatePerCall > 0L) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Pace: +${UsageStatsFormatter.formatTokensCompact(active.burnRatePerCall)}/call",
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = cs.onSurfaceVariant
                                    )
                                    Text(
                                        text = "~$callsLeft calls to limit",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (callsLeft <= 5) HudAmber else cs.onSurfaceVariant
                                    )
                                }
                            }

                            val bd = active.breakdown
                            if (bd != null && bd.total > 0L) {
                                ContextBreakdownBar(breakdown = bd)
                            }
                        }

                        Text(
                            text = "SESSION CUMULATIVE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurfaceVariant
                        )

                        val hitPct = UsageStatsFormatter.formatCacheHitPct(active.inputTokens, active.cacheReadTokens)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MetricTile(
                                label = "Uncached In",
                                value = UsageStatsFormatter.formatTokensCompact(active.inputTokens),
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = if (hitPct != null) "Cache ($hitPct%)" else "Cache Read",
                                value = UsageStatsFormatter.formatTokensCompact(active.cacheReadTokens),
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Output",
                                value = UsageStatsFormatter.formatTokensCompact(active.outputTokens),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MetricTile(
                                label = "Thinking",
                                value = UsageStatsFormatter.formatTokensCompact(active.thinkingTokens),
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Calls",
                                value = active.generationCount.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Est. Cost",
                                value = active.estimatedCostUsd?.let { String.format(Locale.US, "$%.3f", it) } ?: "--",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        val lastCachePct = active.lastTurnCacheHitPct
                        if (lastCachePct != null) {
                            val dropPp = active.cacheDropDeltaPp
                            val hasDrop = dropPp != null || active.cacheDropReason.isNotEmpty()
                            val badgeColor = when {
                                lastCachePct < 50 || hasDrop -> HudAmber
                                else -> HudEmerald
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(cs.surface.copy(alpha = 0.7f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Last Turn Cache",
                                    fontSize = 11.sp,
                                    color = cs.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "$lastCachePct%",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = badgeColor
                                    )
                                    if (hasDrop) {
                                        val dropText = buildString {
                                            if (dropPp != null) append("-${dropPp}pp")
                                            if (active.cacheDropReason.isNotEmpty()) {
                                                if (isNotEmpty()) append(" · ")
                                                append(active.cacheDropReason)
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = HudAmber.copy(alpha = 0.18f)
                                        ) {
                                            Text(
                                                text = dropText,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = HudAmber,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Recent Conversations Seen In-App
            val recentList = remember(state.conversations) {
                state.conversations.values
                    .sortedByDescending { it.updatedAtEpochMs }
                    .take(5)
            }
            if (recentList.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = cs.surfaceVariant.copy(alpha = 0.65f)),
                    border = BorderStroke(0.5.dp, cs.outline.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "RECENT CONVERSATIONS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurfaceVariant
                        )
                        for (item in recentList) {
                            val isCurrent = item.conversationId == active?.conversationId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isCurrent) cs.primary.copy(alpha = 0.12f) else Color.Transparent)
                                    .clickable {
                                        if (item.conversationId != "__active__") {
                                            onSelectConversation(item.conversationId)
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title.ifBlank { item.conversationId.take(8) },
                                        fontSize = 12.sp,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isCurrent) cs.primary else cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = buildString {
                                        if (item.model.isNotEmpty()) append(item.model)
                                        val ratio = item.contextFillRatio
                                        if (ratio != null) {
                                            if (isNotEmpty()) append(" · ")
                                            append("Ctx ${(ratio * 100f).roundToInt()}%")
                                        }
                                    }
                                    if (sub.isNotEmpty()) {
                                        Text(
                                            text = sub,
                                            fontSize = 10.sp,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                val rightTokText = when {
                                    item.billableTokens > 0L -> UsageStatsFormatter.formatTokensCompact(item.billableTokens)
                                    item.estimatedContextTokens > 0L -> UsageStatsFormatter.formatTokensCompact(item.estimatedContextTokens)
                                    else -> "--"
                                }
                                Text(
                                    text = rightTokText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 4. Auto-Compact Control Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surfaceVariant.copy(alpha = 0.65f)),
                border = BorderStroke(0.5.dp, cs.outline.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AUTO-COMPACT (IN-APP)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurfaceVariant
                            )
                            Text(
                                text = when {
                                    !autoCompactEnabled -> "Off — compact manually with /compact"
                                    isActiveConvCompactedPending -> "Compacted once — waiting for next turn's reduced context"
                                    else -> "Sends /compact once when idle at ${UsageStatsFormatter.formatTokensCompact(autoCompactThresholdTokens)}"
                                },
                                fontSize = 11.sp,
                                color = if (autoCompactEnabled && isActiveConvCompactedPending) HudEmerald else cs.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoCompactEnabled,
                            onCheckedChange = onToggleAutoCompact
                        )
                    }
                    if (autoCompactEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AutoCompactPolicy.PRESET_THRESHOLDS.forEach { preset ->
                                val selected = preset == autoCompactThresholdTokens
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSelectAutoCompactThreshold(preset) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) cs.primary.copy(alpha = 0.2f) else cs.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) cs.primary else cs.outline.copy(alpha = 0.4f)
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = UsageStatsFormatter.formatTokensCompact(preset),
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            fontFamily = FontFamily.Monospace,
                                            color = if (selected) cs.primary else cs.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Footer controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Show HUD Bar",
                        fontSize = 13.sp,
                        color = cs.onSurface
                    )
                    Switch(
                        checked = showUsageHud,
                        onCheckedChange = onToggleHudVisible
                    )
                }

                TextButton(onClick = onCopyDiagnostics) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy Diagnostics", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = cs.surface.copy(alpha = 0.8f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = cs.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ContextBreakdownBar(breakdown: ContextBreakdown) {
    val cs = MaterialTheme.colorScheme
    val total = breakdown.total.toFloat()
    if (total <= 0f) return

    val segments = remember(breakdown) {
        listOf(
            Triple("Msg", breakdown.messages, Color(0xFF6366F1)),
            Triple("Tools", breakdown.toolsMcp, Color(0xFF06B6D4)),
            Triple("Sys", breakdown.system, Color(0xFF8B5CF6)),
            Triple("Rules", breakdown.rulesSkills, Color(0xFFF59E0B)),
            Triple("Other", breakdown.other, Color(0xFF94A3B8))
        ).filter { it.second > 0L }
    }

    if (segments.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(cs.surface)
        ) {
            segments.forEach { (_, tok, color) ->
                val weight = (tok.toFloat() / total).coerceAtLeast(0.015f)
                Box(
                    modifier = Modifier
                        .weight(weight)
                        .height(6.dp)
                        .background(color)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            segments.take(4).forEach { (label, tok, color) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(color, CircleShape)
                    )
                    Text(
                        text = "$label ${UsageStatsFormatter.formatTokensCompact(tok)}",
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
