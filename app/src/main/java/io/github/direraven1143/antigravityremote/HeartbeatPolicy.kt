package io.github.direraven1143.antigravityremote

enum class HeartbeatAction {
    PING,
    SKIP_TICK,
    PAUSE_AND_STOP_SERVICE
}

object HeartbeatPolicy {
    const val HEARTBEAT_INTERVAL_MS: Long = 25_000L
    const val WIFI_BACKGROUND_TIMEOUT_MS: Long = 60L * 60L * 1000L
    const val CELLULAR_BACKGROUND_TIMEOUT_MS: Long = 15L * 60L * 1000L

    fun evaluate(
        keepAliveEnabled: Boolean,
        isActivityResumed: Boolean,
        backgroundedForMs: Long,
        isUnmeteredNetwork: Boolean,
        isPowerSaveMode: Boolean,
        hasValidatedInternet: Boolean,
        isRemoteInstanceUrl: Boolean
    ): HeartbeatAction {
        if (!keepAliveEnabled) {
            return HeartbeatAction.PAUSE_AND_STOP_SERVICE
        }
        if (!isActivityResumed && isPowerSaveMode) {
            return HeartbeatAction.PAUSE_AND_STOP_SERVICE
        }
        if (!isActivityResumed) {
            val timeoutMs = if (isUnmeteredNetwork) {
                WIFI_BACKGROUND_TIMEOUT_MS
            } else {
                CELLULAR_BACKGROUND_TIMEOUT_MS
            }
            if (backgroundedForMs >= timeoutMs) {
                return HeartbeatAction.PAUSE_AND_STOP_SERVICE
            }
        }
        if (!hasValidatedInternet || !isRemoteInstanceUrl) {
            return HeartbeatAction.SKIP_TICK
        }
        return HeartbeatAction.PING
    }
}
