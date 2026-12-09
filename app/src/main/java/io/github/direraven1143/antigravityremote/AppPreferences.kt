package io.github.direraven1143.antigravityremote

import android.content.Context
import android.content.SharedPreferences

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isImmersiveMode(): Boolean = prefs.getBoolean(KEY_IMMERSIVE_MODE, true)

    fun setImmersiveMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_IMMERSIVE_MODE, enabled).apply()
    }

    fun isKeepAliveEnabled(): Boolean = prefs.getBoolean(KEY_KEEP_ALIVE, false)

    fun setKeepAliveEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_ALIVE, enabled).apply()
    }

    fun isKeepScreenOn(): Boolean = prefs.getBoolean(KEY_KEEP_SCREEN_ON, false)

    fun setKeepScreenOn(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, enabled).apply()
    }

    fun isDesktopViewportMode(): Boolean = prefs.getBoolean(KEY_DESKTOP_VIEWPORT, false)

    fun setDesktopViewportMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DESKTOP_VIEWPORT, enabled).apply()
    }

    fun isQuickBarVisible(): Boolean = prefs.getBoolean(KEY_QUICK_BAR_VISIBLE, true)

    fun setQuickBarVisible(visible: Boolean) {
        prefs.edit().putBoolean(KEY_QUICK_BAR_VISIBLE, visible).apply()
    }

    fun getLastVisitedUrl(): String? = prefs.getString(KEY_LAST_URL, null)

    fun setLastVisitedUrl(url: String) {
        prefs.edit().putString(KEY_LAST_URL, url).apply()
    }

    fun isUsageHudVisible(): Boolean = prefs.getBoolean(KEY_USAGE_HUD_VISIBLE, true)

    fun setUsageHudVisible(visible: Boolean) {
        prefs.edit().putBoolean(KEY_USAGE_HUD_VISIBLE, visible).apply()
    }

    fun getCachedUsageJson(): String? = prefs.getString(KEY_USAGE_CACHE_JSON, null)

    fun setCachedUsageJson(json: String) {
        prefs.edit().putString(KEY_USAGE_CACHE_JSON, json).apply()
    }

    fun isAutoCompactEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_COMPACT_ENABLED, true)

    fun setAutoCompactEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_COMPACT_ENABLED, enabled).apply()
    }

    fun getAutoCompactThresholdTokens(): Long =
        prefs.getLong(KEY_AUTO_COMPACT_THRESHOLD, 300_000L).coerceAtLeast(50_000L)

    fun setAutoCompactThresholdTokens(tokens: Long) {
        prefs.edit().putLong(KEY_AUTO_COMPACT_THRESHOLD, tokens.coerceAtLeast(50_000L)).apply()
    }

    fun getLastSeenVersionCode(): Long = prefs.getLong(KEY_LAST_SEEN_VERSION_CODE, -1L)

    fun setLastSeenVersionCode(versionCode: Long) {
        prefs.edit().putLong(KEY_LAST_SEEN_VERSION_CODE, versionCode).apply()
    }

    fun getAutoCompactLedger(): Map<String, CompactLedgerEntry> {
        val raw = prefs.getString(KEY_AUTO_COMPACT_LEDGER_JSON, null)
        if (raw != null) {
            return AutoCompactPolicy.decodeLedgerJson(raw)
        }
        // Seamless one-time migration from v1.4.30-v1.4.34 preferences so previously compacted chats stay locked
        var migrated = emptyMap<String, CompactLedgerEntry>()
        val nowMs = System.currentTimeMillis()
        val legacySingleCid = UsageStatsParser.normalizeConversationId(
            prefs.getString(KEY_LAST_AUTO_COMPACT_CONV_ID, "") ?: ""
        )
        val legacySingleAt = prefs.getLong(KEY_LAST_AUTO_COMPACT_AT_MS, 0L)
        val legacySingleGen = prefs.getInt(KEY_LAST_AUTO_COMPACT_GEN_COUNT, 0)
        if (legacySingleCid.isNotBlank() && legacySingleCid != "__active__" && legacySingleAt > 0L) {
            migrated = AutoCompactPolicy.recordCompacted(
                migrated,
                legacySingleCid,
                legacySingleAt,
                legacySingleGen,
                0L
            )
        }
        val legacySet = prefs.getStringSet(KEY_COMPACTED_AWAITING_TURN_CONVS, emptySet()) ?: emptySet()
        for (id in legacySet) {
            val norm = UsageStatsParser.normalizeConversationId(id)
            if (norm.isNotBlank() && norm != "__active__") {
                migrated = AutoCompactPolicy.recordCompacted(migrated, norm, nowMs, 0, 0L)
            }
        }
        val cachedJson = prefs.getString(KEY_USAGE_CACHE_JSON, null)
        if (!cachedJson.isNullOrBlank()) {
            runCatching {
                val root = org.json.JSONObject(cachedJson)
                val convs = root.optJSONArray("conversations")
                if (convs != null) {
                    for (i in 0 until convs.length()) {
                        val c = convs.optJSONObject(i) ?: continue
                        val src = c.optString("contextSource", "")
                        val cid = UsageStatsParser.normalizeConversationId(c.optString("conversationId", ""))
                        if (cid.isNotBlank() && cid != "__active__" &&
                            (src.equals("compacted", ignoreCase = true) || src.equals("compact_est", ignoreCase = true) || cid in migrated)
                        ) {
                            migrated = AutoCompactPolicy.recordCompacted(
                                migrated,
                                cid,
                                c.optLong("compactedAtEpochMs", nowMs).takeIf { it > 0L } ?: nowMs,
                                c.optInt("generationCount", 0),
                                c.optLong("estimatedContextTokens", 0L)
                            )
                        }
                    }
                }
            }
        }
        setAutoCompactLedger(migrated)
        return migrated
    }

    fun setAutoCompactLedger(ledger: Map<String, CompactLedgerEntry>) {
        prefs.edit().putString(KEY_AUTO_COMPACT_LEDGER_JSON, AutoCompactPolicy.encodeLedgerJson(ledger)).apply()
    }

    fun isCleanWebRtcMode(): Boolean = prefs.getBoolean(KEY_CLEAN_WEBRTC_MODE, true)

    fun setCleanWebRtcMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CLEAN_WEBRTC_MODE, enabled).commit()
    }

    fun getLastProcessRestartAtMs(): Long = prefs.getLong(KEY_LAST_PROCESS_RESTART_AT_MS, 0L)

    fun setLastProcessRestartAtMs(tsMs: Long) {
        prefs.edit().putLong(KEY_LAST_PROCESS_RESTART_AT_MS, tsMs).commit()
    }

    fun isChineseUiEnabled(): Boolean = prefs.getBoolean(KEY_CHINESE_UI_ENABLED, true)

    fun setChineseUiEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CHINESE_UI_ENABLED, enabled).apply()
    }

    fun isImageCompressionEnabled(): Boolean = prefs.getBoolean(KEY_IMAGE_COMPRESSION_ENABLED, true)

    fun setImageCompressionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_IMAGE_COMPRESSION_ENABLED, enabled).apply()
    }

    fun isBiometricLockEnabled(): Boolean = prefs.getBoolean(KEY_BIOMETRIC_LOCK_ENABLED, false)

    fun setBiometricLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_LOCK_ENABLED, enabled).apply()
    }

    fun getLockedAccountIndex(): Int? {
        val raw = prefs.getInt(KEY_LOCKED_ACCOUNT_INDEX, -1)
        return if (raw >= 0) raw else null
    }

    fun setLockedAccountIndex(index: Int) {
        prefs.edit().putInt(KEY_LOCKED_ACCOUNT_INDEX, index.coerceAtLeast(0)).apply()
    }

    fun isBackgroundAlertsEnabled(): Boolean = prefs.getBoolean(KEY_BACKGROUND_ALERTS_ENABLED, true)

    fun setBackgroundAlertsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BACKGROUND_ALERTS_ENABLED, enabled).apply()
    }

    fun isDangerHighlightEnabled(): Boolean = prefs.getBoolean(KEY_DANGER_HIGHLIGHT_ENABLED, true)

    fun setDangerHighlightEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DANGER_HIGHLIGHT_ENABLED, enabled).apply()
    }

    fun isPrivacyScreenSecureEnabled(): Boolean = prefs.getBoolean(KEY_PRIVACY_SCREEN_SECURE, false)

    fun setPrivacyScreenSecureEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PRIVACY_SCREEN_SECURE, enabled).apply()
    }

    fun getCustomQuickPhrases(): List<QuickPhrase> =
        CustomQuickPhrases.decodeJson(prefs.getString(KEY_CUSTOM_QUICK_PHRASES_JSON, null))

    fun setCustomQuickPhrases(phrases: List<QuickPhrase>) {
        prefs.edit().putString(KEY_CUSTOM_QUICK_PHRASES_JSON, CustomQuickPhrases.encodeJson(phrases)).apply()
    }

    fun getAccountAliases(): Map<Int, String> =
        CustomQuickPhrases.decodeAccountAliases(prefs.getString(KEY_ACCOUNT_ALIASES_JSON, null))

    fun setAccountAliases(aliases: Map<Int, String>) {
        prefs.edit().putString(KEY_ACCOUNT_ALIASES_JSON, CustomQuickPhrases.encodeAccountAliases(aliases)).apply()
    }

    fun isAutoCheckUpdatesEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_CHECK_UPDATES_ENABLED, true)

    fun setAutoCheckUpdatesEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_CHECK_UPDATES_ENABLED, enabled).apply()
    }

    fun getLastUpdateCheckAtMs(): Long = prefs.getLong(KEY_LAST_UPDATE_CHECK_AT_MS, 0L)

    fun setLastUpdateCheckAtMs(timestampMs: Long) {
        prefs.edit().putLong(KEY_LAST_UPDATE_CHECK_AT_MS, timestampMs).apply()
    }

    fun getSkippedUpdateVersionCode(): Long = prefs.getLong(KEY_SKIPPED_UPDATE_VERSION_CODE, 0L)

    fun setSkippedUpdateVersionCode(versionCode: Long) {
        prefs.edit().putLong(KEY_SKIPPED_UPDATE_VERSION_CODE, versionCode).apply()
    }

    companion object {
        private const val PREFS_NAME = "antigravity_remote_prefs"
        private const val KEY_IMMERSIVE_MODE = "immersive_mode_v2"
        private const val KEY_KEEP_ALIVE = "keep_alive_service_v2"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_DESKTOP_VIEWPORT = "desktop_viewport_mode"
        private const val KEY_QUICK_BAR_VISIBLE = "quick_bar_visible"
        private const val KEY_LAST_URL = "last_visited_url_v1"
        private const val KEY_USAGE_HUD_VISIBLE = "usage_hud_visible_v1"
        private const val KEY_USAGE_CACHE_JSON = "usage_cache_json_v1"
        private const val KEY_AUTO_COMPACT_ENABLED = "auto_compact_enabled_v1"
        private const val KEY_AUTO_COMPACT_THRESHOLD = "auto_compact_threshold_v1"
        private const val KEY_LAST_SEEN_VERSION_CODE = "last_seen_version_code_v1"
        private const val KEY_LAST_AUTO_COMPACT_CONV_ID = "last_auto_compact_conv_id_v1"
        private const val KEY_LAST_AUTO_COMPACT_AT_MS = "last_auto_compact_at_ms_v1"
        private const val KEY_LAST_AUTO_COMPACT_GEN_COUNT = "last_auto_compact_gen_count_v1"
        private const val KEY_COMPACTED_AWAITING_TURN_CONVS = "compacted_awaiting_turn_convs_v1"
        private const val KEY_AUTO_COMPACT_LEDGER_JSON = "auto_compact_ledger_v1"
        private const val KEY_CLEAN_WEBRTC_MODE = "clean_webrtc_mode_v1"
        private const val KEY_LAST_PROCESS_RESTART_AT_MS = "last_process_restart_at_ms_v1"
        private const val KEY_CHINESE_UI_ENABLED = "chinese_ui_enabled_v1"
        private const val KEY_IMAGE_COMPRESSION_ENABLED = "image_compression_enabled_v1"
        private const val KEY_BIOMETRIC_LOCK_ENABLED = "biometric_lock_enabled_v1"
        private const val KEY_LOCKED_ACCOUNT_INDEX = "locked_google_authuser_index_v1"
        private const val KEY_BACKGROUND_ALERTS_ENABLED = "background_alerts_enabled_v1"
        private const val KEY_DANGER_HIGHLIGHT_ENABLED = "danger_highlight_enabled_v1"
        private const val KEY_PRIVACY_SCREEN_SECURE = "privacy_screen_secure_v1"
        private const val KEY_CUSTOM_QUICK_PHRASES_JSON = "custom_quick_phrases_v1"
        private const val KEY_ACCOUNT_ALIASES_JSON = "account_aliases_v1"
        private const val KEY_AUTO_CHECK_UPDATES_ENABLED = "auto_check_updates_enabled_v1"
        private const val KEY_LAST_UPDATE_CHECK_AT_MS = "last_update_check_at_ms_v1"
        private const val KEY_SKIPPED_UPDATE_VERSION_CODE = "skipped_update_version_code_v1"
    }
}
