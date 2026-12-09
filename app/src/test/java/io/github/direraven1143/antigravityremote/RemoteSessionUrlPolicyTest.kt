package io.github.direraven1143.antigravityremote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteSessionUrlPolicyTest {

    @Test
    fun acceptsOnlyValidHttpsAntigravityRemoteInstanceUrls() {
        val validWithChat =
            "https://antigravity.google.com/r/4cdf1626-0927-4dc1-86ef-ed8d366aefdf-v2?p=c%2Fbf9b4cc9-f7ea-4d33-b2c6-205a7579139b%3Fproject%3Ddefault-cli-project"
        val validRootInstance =
            "https://antigravity.google.com/r/4cdf1626-0927-4dc1-86ef-ed8d366aefdf-v2"

        assertTrue(AntigravityConfig.isRemoteInstanceUrl(validWithChat))
        assertTrue(AntigravityConfig.isRemoteInstanceUrl(validRootInstance))

        assertFalse(AntigravityConfig.isRemoteInstanceUrl(null))
        assertFalse(AntigravityConfig.isRemoteInstanceUrl(""))
        assertFalse(AntigravityConfig.isRemoteInstanceUrl("https://antigravity.google.com"))
        assertFalse(AntigravityConfig.isRemoteInstanceUrl("https://antigravity.google.com/remote?path=%2Fview%2Fremote-control"))
        assertFalse(AntigravityConfig.isRemoteInstanceUrl("https://accounts.google.com/ServiceLogin?continue=https://antigravity.google.com/r/abc"))
        assertFalse(AntigravityConfig.isRemoteInstanceUrl("http://antigravity.google.com/r/4cdf1626-v2"))
        assertFalse(AntigravityConfig.isRemoteInstanceUrl("https://antigravity.google.com/r/"))
    }

    @Test
    fun resolveInitialLaunchUrlPrefersDeepLinkThenPersistedRemoteInstanceThenPortal() {
        val savedRemote =
            "https://antigravity.google.com/r/4cdf1626-0927-4dc1-86ef-ed8d366aefdf-v2?p=c%2Fbf9b4cc9-f7ea-4d33-b2c6-205a7579139b"
        val deepLink =
            "https://antigravity.google.com/r/99999999-0927-4dc1-86ef-ed8d366aefdf-v2"

        assertEquals(deepLink, AntigravityConfig.resolveInitialLaunchUrl(deepLink, savedRemote))
        assertEquals(savedRemote, AntigravityConfig.resolveInitialLaunchUrl(null, savedRemote))
        assertEquals(
            AntigravityConfig.OFFICIAL_PORTAL_URL,
            AntigravityConfig.resolveInitialLaunchUrl(null, "https://antigravity.google.com/remote?path=%2Fview%2Fremote-control")
        )
        assertEquals(
            AntigravityConfig.OFFICIAL_PORTAL_URL,
            AntigravityConfig.resolveInitialLaunchUrl(null, null)
        )
    }

    @Test
    fun extractsBaseInstanceIdAndTargetRouteEvenWithUnescapedUrlChars() {
        val savedRemote =
            "https://antigravity.google.com/r/4cdf1626-0927-4dc1-86ef-ed8d366aefdf-v2?p=c%2Ff582d19e-776b-4cd7-bc11-aba4f4795106%3Fproject%3Ddefault-cli-project"
        val unescapedPortal =
            "https://antigravity.google.com/remote?path=/view/remote-control&title=My Host [1]"
        val unescapedRemote =
            "https://antigravity.google.com/r/4cdf1626-0927-4dc1-86ef-ed8d366aefdf-v2?p=c/abc&note=raw space"

        assertEquals(
            "4cdf1626-0927-4dc1-86ef-ed8d366aefdf",
            AntigravityConfig.extractRemoteBaseInstanceId(savedRemote)
        )
        assertEquals(
            "4cdf1626-0927-4dc1-86ef-ed8d366aefdf",
            AntigravityConfig.extractRemoteBaseInstanceId(unescapedRemote)
        )
        assertEquals(
            "c/f582d19e-776b-4cd7-bc11-aba4f4795106?project=default-cli-project",
            AntigravityConfig.extractRemoteTargetP(savedRemote)
        )
        assertTrue(AntigravityConfig.isHostPickerPortalUrl(unescapedPortal))
        assertEquals("", AntigravityConfig.extractRemoteBaseInstanceId("https://antigravity.google.com/remote"))
        assertEquals("", AntigravityConfig.extractRemoteTargetP("https://antigravity.google.com/r/4cdf1626-v2"))
    }

    @Test
    fun identifiesHostPickerPortalUrlsWithoutMatchingRemoteOrAuthPages() {
        assertTrue(AntigravityConfig.isHostPickerPortalUrl("https://antigravity.google.com"))
        assertTrue(AntigravityConfig.isHostPickerPortalUrl("https://antigravity.google.com/remote"))
        assertTrue(AntigravityConfig.isHostPickerPortalUrl("https://antigravity.google.com/remote?path=%2Fview%2Fremote-control"))
        assertTrue(AntigravityConfig.isHostPickerPortalUrl("https://antigravity.google.com/view/remote-control"))

        assertFalse(AntigravityConfig.isHostPickerPortalUrl("https://antigravity.google.com/r/4cdf1626-0927-4dc1-86ef-ed8d366aefdf-v2"))
        assertFalse(AntigravityConfig.isHostPickerPortalUrl("https://accounts.google.com/v3/signin/identifier"))
        assertFalse(AntigravityConfig.isHostPickerPortalUrl(null))
        assertFalse(AntigravityConfig.isHostPickerPortalUrl(""))
    }

    @Test
    fun masksAllConnectionStagesUntilRemoteWorkspaceIsReady() {
        val savedRemote =
            "https://antigravity.google.com/r/4cdf1626-0927-4dc1-86ef-ed8d366aefdf-v2?p=c%2Fbf9b4cc9-f7ea-4d33-b2c6-205a7579139b"

        // 1. Cold launch / upgrade / reload booting /r/ before workspace is ready -> MASKED
        assertTrue(
            AntigravityConfig.shouldMaskRemoteRecoveryOverlay(
                currentUrl = savedRemote,
                savedRemoteUrl = savedRemote,
                userRequestedHostPicker = false,
                remoteSessionReady = false,
                remoteDisconnectCardVisible = false,
                portalConfirmedAuthPage = false,
                hasConnectionError = false
            )
        )

        // 2. Healthy /r/ session once workspace + live transport confirmed -> UNMASKED
        assertFalse(
            AntigravityConfig.shouldMaskRemoteRecoveryOverlay(
                currentUrl = savedRemote,
                savedRemoteUrl = savedRemote,
                userRequestedHostPicker = false,
                remoteSessionReady = true,
                remoteDisconnectCardVisible = false,
                portalConfirmedAuthPage = false,
                hasConnectionError = false
            )
        )

        // 3. Google renders "Instance disconnected" card on /r/ even after session was ready -> MASKED
        assertTrue(
            AntigravityConfig.shouldMaskRemoteRecoveryOverlay(
                currentUrl = savedRemote,
                savedRemoteUrl = savedRemote,
                userRequestedHostPicker = false,
                remoteSessionReady = true,
                remoteDisconnectCardVisible = true,
                portalConfirmedAuthPage = false,
                hasConnectionError = false
            )
        )

        // 4. Google redirects /r/ to /remote ("Remote Control Instances / Offline") -> MASKED
        assertTrue(
            AntigravityConfig.shouldMaskRemoteRecoveryOverlay(
                currentUrl = "https://antigravity.google.com/remote",
                savedRemoteUrl = savedRemote,
                userRequestedHostPicker = false,
                remoteSessionReady = false,
                remoteDisconnectCardVisible = false,
                portalConfirmedAuthPage = false,
                hasConnectionError = false
            )
        )

        // 5. User tapped "Switch Instance" -> NEVER masked
        assertFalse(
            AntigravityConfig.shouldMaskRemoteRecoveryOverlay(
                currentUrl = "https://antigravity.google.com/remote",
                savedRemoteUrl = savedRemote,
                userRequestedHostPicker = true,
                remoteSessionReady = false,
                remoteDisconnectCardVisible = true,
                portalConfirmedAuthPage = false,
                hasConnectionError = false
            )
        )

        // 6. Google Auth redirect or confirmed sign-in page -> NEVER masked
        assertFalse(
            AntigravityConfig.shouldMaskRemoteRecoveryOverlay(
                currentUrl = "https://accounts.google.com/ServiceLogin",
                savedRemoteUrl = savedRemote,
                userRequestedHostPicker = false,
                remoteSessionReady = false,
                remoteDisconnectCardVisible = false,
                portalConfirmedAuthPage = false,
                hasConnectionError = false
            )
        )
        assertFalse(
            AntigravityConfig.shouldMaskRemoteRecoveryOverlay(
                currentUrl = "https://antigravity.google.com/login",
                savedRemoteUrl = savedRemote,
                userRequestedHostPicker = false,
                remoteSessionReady = false,
                remoteDisconnectCardVisible = false,
                portalConfirmedAuthPage = true,
                hasConnectionError = false
            )
        )

        // 7. First-time user with no saved /r/ URL -> NEVER masked
        assertFalse(
            AntigravityConfig.shouldMaskRemoteRecoveryOverlay(
                currentUrl = "https://antigravity.google.com/remote",
                savedRemoteUrl = null,
                userRequestedHostPicker = false,
                remoteSessionReady = false,
                remoteDisconnectCardVisible = false,
                portalConfirmedAuthPage = false,
                hasConnectionError = false
            )
        )
    }

    @Test
    fun disconnectAndHostPickerScriptsPreserveShadowDomAndLoadingSafety() {
        val docStart = AntigravityConfig.NATIVE_FEEL_INJECTION_SCRIPT
        assertFalse(docStart.contains("const fullTextLow = (root.textContent"))
        assertTrue(docStart.contains("__agyCheckRemoteWorkspaceReady"))

        val pickerScript = AntigravityConfig.buildHostPickerOfflineCheckAndRefreshScript(
            clickRefresh = true,
            autoSelectOnline = true,
            savedRemoteUrl = "https://antigravity.google.com/r/4cdf1626-v2"
        )
        assertTrue(pickerScript.contains("AUTH_REQUIRED"))
        assertFalse(pickerScript.contains("if (bodyText.indexOf('remote control') === -1) return 'NOT_HOST_PICKER'"))
    }

    @Test
    fun disconnectOverlayDetectorIgnoresChatProseAndRequiresStructuralCardProof() {
        val docStart = AntigravityConfig.NATIVE_FEEL_INJECTION_SCRIPT
        // Must skip prose/code/list containers so chat messages quoting "Instance disconnected"
        // or "Go to Instance Selector" never trigger false watchdog_overlay reloads.
        assertTrue(docStart.contains("isInsideProseOrCode"))
        // Must detect the real "Go to Instance Selector" interactive button specifically.
        assertTrue(docStart.contains("isSelectorButton"))
        // Must guard empty-state card / booting text against a mounted visible composer.
        assertTrue(docStart.contains("hasVisibleComposer"))
    }

    @Test
    fun fastReconnectNeverKillsConnectingWebSocketsAndWorkspaceReadyUnmasksOnComposer() {
        val fastReconnect = AntigravityConfig.buildFastReconnectScript(
            idleMs = 15_000L,
            networkChanged = true,
            force = false
        )
        assertFalse(fastReconnect.contains("ws.readyState === 0"))
        assertTrue(fastReconnect.contains("rxAge > 40000"))

        val docStart = AntigravityConfig.NATIVE_FEEL_INJECTION_SCRIPT
        assertTrue(docStart.contains("if (hasComposer && !hasDroppedPc)"))
        assertTrue(docStart.contains("(Date.now() - bootAt) >= 4500"))

        // User-dismissed mask escape hatch always unmasks.
        assertFalse(
            AntigravityConfig.shouldMaskRemoteRecoveryOverlay(
                currentUrl = "https://antigravity.google.com/r/4cdf1626-v2",
                savedRemoteUrl = "https://antigravity.google.com/r/4cdf1626-v2",
                userRequestedHostPicker = false,
                remoteSessionReady = false,
                remoteDisconnectCardVisible = false,
                portalConfirmedAuthPage = false,
                hasConnectionError = false,
                userDismissedMask = true
            )
        )
    }

    @Test
    fun sessionHealthScriptDetectsWedgedRtcWithZeroOpenDataChannels() {
        val healthScript = AntigravityConfig.buildCheckSessionHealthScript()
        assertTrue(healthScript.contains("rtcDataChannelWedged"))
        assertTrue(healthScript.contains("__agyOpenDcCount"))
    }

    @Test
    fun cleanWebRtcModeGuardsWebSocketAndRtcMonkeyPatches() {
        val cleanScript = AntigravityConfig.buildDocumentStartScript(cleanWebRtcMode = true)
        assertTrue(cleanScript.startsWith("window.__AGY_CLEAN_WEBRTC_MODE__ = true;"))
        assertTrue(cleanScript.contains("if (!window.__AGY_CLEAN_WEBRTC_MODE__)"))

        val fullScript = AntigravityConfig.buildDocumentStartScript(cleanWebRtcMode = false)
        assertTrue(fullScript.startsWith("window.__AGY_CLEAN_WEBRTC_MODE__ = false;"))
    }

    @Test
    fun alreadyCompactedDomGuardIgnoresLeftAlignedEmptyReplyActionFooter() {
        val docStart = AntigravityConfig.NATIVE_FEEL_INJECTION_SCRIPT
        assertTrue(docStart.contains("isMetaOrActionItem"))
        assertTrue(docStart.contains("isBtn: isBtn"))
    }

    @Test
    fun keepAliveHeartbeatScriptPingsRemoteOriginWithoutTouchingWebRtc() {
        val hb = AntigravityConfig.buildKeepAliveHeartbeatScript()
        assertTrue(hb.contains("method: 'HEAD'"))
        assertTrue(hb.contains("cache: 'no-store'"))
        assertTrue(hb.contains("__agyLastKeepAliveAt"))
        assertTrue(hb.contains("SKIP_ACTIVE"))
        assertFalse(hb.contains("RTCPeerConnection"))
        assertFalse(hb.contains("ws.close"))
    }
}
