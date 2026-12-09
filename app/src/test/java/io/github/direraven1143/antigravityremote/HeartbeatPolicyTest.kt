package io.github.direraven1143.antigravityremote

import org.junit.Assert.assertEquals
import org.junit.Test

class HeartbeatPolicyTest {

    @Test
    fun foregroundAlwaysPingsWhenOnlineOnRemoteEvenInBatterySaver() {
        val action = HeartbeatPolicy.evaluate(
            keepAliveEnabled = true,
            isActivityResumed = true,
            backgroundedForMs = 0L,
            isUnmeteredNetwork = false,
            isPowerSaveMode = true,
            hasValidatedInternet = true,
            isRemoteInstanceUrl = true
        )
        assertEquals(HeartbeatAction.PING, action)
    }

    @Test
    fun backgroundWifiPingsUnder60MinAndPausesAt60Min() {
        assertEquals(
            HeartbeatAction.PING,
            HeartbeatPolicy.evaluate(
                keepAliveEnabled = true,
                isActivityResumed = false,
                backgroundedForMs = 59L * 60L * 1000L,
                isUnmeteredNetwork = true,
                isPowerSaveMode = false,
                hasValidatedInternet = true,
                isRemoteInstanceUrl = true
            )
        )
        assertEquals(
            HeartbeatAction.PAUSE_AND_STOP_SERVICE,
            HeartbeatPolicy.evaluate(
                keepAliveEnabled = true,
                isActivityResumed = false,
                backgroundedForMs = 60L * 60L * 1000L,
                isUnmeteredNetwork = true,
                isPowerSaveMode = false,
                hasValidatedInternet = true,
                isRemoteInstanceUrl = true
            )
        )
    }

    @Test
    fun backgroundCellularPingsUnder15MinAndPausesAt15Min() {
        assertEquals(
            HeartbeatAction.PING,
            HeartbeatPolicy.evaluate(
                keepAliveEnabled = true,
                isActivityResumed = false,
                backgroundedForMs = 14L * 60L * 1000L,
                isUnmeteredNetwork = false,
                isPowerSaveMode = false,
                hasValidatedInternet = true,
                isRemoteInstanceUrl = true
            )
        )
        assertEquals(
            HeartbeatAction.PAUSE_AND_STOP_SERVICE,
            HeartbeatPolicy.evaluate(
                keepAliveEnabled = true,
                isActivityResumed = false,
                backgroundedForMs = 15L * 60L * 1000L,
                isUnmeteredNetwork = false,
                isPowerSaveMode = false,
                hasValidatedInternet = true,
                isRemoteInstanceUrl = true
            )
        )
    }

    @Test
    fun backgroundBatterySaverPausesImmediately() {
        val action = HeartbeatPolicy.evaluate(
            keepAliveEnabled = true,
            isActivityResumed = false,
            backgroundedForMs = 30_000L,
            isUnmeteredNetwork = true,
            isPowerSaveMode = true,
            hasValidatedInternet = true,
            isRemoteInstanceUrl = true
        )
        assertEquals(HeartbeatAction.PAUSE_AND_STOP_SERVICE, action)
    }

    @Test
    fun offlineOrNonRemoteSkipsTickWithoutStoppingService() {
        assertEquals(
            HeartbeatAction.SKIP_TICK,
            HeartbeatPolicy.evaluate(
                keepAliveEnabled = true,
                isActivityResumed = false,
                backgroundedForMs = 60_000L,
                isUnmeteredNetwork = true,
                isPowerSaveMode = false,
                hasValidatedInternet = false,
                isRemoteInstanceUrl = true
            )
        )
        assertEquals(
            HeartbeatAction.SKIP_TICK,
            HeartbeatPolicy.evaluate(
                keepAliveEnabled = true,
                isActivityResumed = false,
                backgroundedForMs = 60_000L,
                isUnmeteredNetwork = true,
                isPowerSaveMode = false,
                hasValidatedInternet = true,
                isRemoteInstanceUrl = false
            )
        )
    }
}
