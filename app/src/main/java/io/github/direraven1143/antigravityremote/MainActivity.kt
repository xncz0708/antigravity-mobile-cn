package io.github.direraven1143.antigravityremote

import android.Manifest
import android.app.Activity
import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.MediaStore
import android.provider.Settings
import android.util.Base64
import android.view.HapticFeedbackConstants
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.MimeTypeMap
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardCommandKey
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhotoSizeSelectLarge
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.webkit.ScriptHandler
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val AntigravityDarkColorScheme = darkColorScheme(
    primary = Color(0xFF818CF8),
    onPrimary = Color(0xFF0B0F19),
    primaryContainer = Color(0xFF38BDF8),
    onPrimaryContainer = Color(0xFF0B0F19),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF0B0F19),
    background = Color(0xFF0B0F19),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF131B2E),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF334155)
)

private val AntigravityLightColorScheme = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0284C7),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1)
)

private val AgyEmeraldOnline = Color(0xFF10B981)
private val AgyAmberWarn = Color(0xFFF59E0B)
private val AgyDanger = Color(0xFFEF4444)

data class PendingChatNavigation(
    val conversationId: String,
    val hostName: String?,
    val requestId: Long
)

private data class PendingPromptDispatch(
    val prompt: String,
    val clipTitle: String,
    val successMsg: String,
    val fallbackMsg: String,
    val markCompactConv: ConversationUsageSnapshot?
)

class MainActivity : FragmentActivity() {

    private var webViewRef: WebView? = null
    private var docStartScriptHandlers: List<ScriptHandler> = emptyList()
    private var fileUploadCallback: ValueCallback<Array<Uri>>? = null
    private var cameraPhotoUri: Uri? = null
    private var cameraPhotoFile: File? = null
    private var pendingWebPermissionRequest: PermissionRequest? = null

    private val incomingSharePromptState = mutableStateOf<String?>(null)
    private val deepLinkUrlState = mutableStateOf<String?>(null)
    private val pendingChatNavState = mutableStateOf<PendingChatNavigation?>(null)
    private val usageRefreshTickState = mutableIntStateOf(0)
    private val webViewGenerationState = mutableIntStateOf(0)
    private val keepAliveEnabledState = mutableStateOf(false)
    private val isAppLockedState = mutableStateOf(false)
    private var lastStoppedAtMs: Long = 0L
    private var biometricPromptInFlight: Boolean = false

    private var lastPauseTimestampMs: Long = 0L
    private var heartbeatBackgroundedAtMs: Long = 0L
    private var lastDeepLinkLoadAtMs: Long = 0L
    private var isActivityResumed: Boolean = false
    private var networkChangedWhilePaused: Boolean = false

    @Volatile
    private var activeNetworkHandle: Long? = null

    @Volatile
    private var activeTransportKind: String = ""

    @Volatile
    private var networkWasLost: Boolean = false
    private var networkCallbackRegistered: Boolean = false

    private val mainHandler = Handler(Looper.getMainLooper())
    private val pendingRecoveryRunnables = mutableListOf<Runnable>()
    private val pendingWatchdogRunnables = mutableListOf<Runnable>()
    private val pendingHostPickerRunnables = mutableListOf<Runnable>()
    private var pendingDelayedReloadRunnable: Runnable? = null
    private var pendingDirectRemoteRestoreRunnable: Runnable? = null
    private var pendingNetworkRecoveryRunnable: Runnable? = null
    private var foregroundMonitorScheduled: Boolean = false
    private var keepAliveHeartbeatScheduled: Boolean = false
    private var healthyMonitorTicks: Int = 0
    private var lastAutoReloadAtMs: Long = 0L
    private var consecutiveAutoReloads: Int = 0
    private var consecutiveOfflineHostPickerTicks: Int = 0
    private var consecutiveOnlineAutoSelectTicks: Int = 0
    private var lastDirectRemoteRestoreAtMs: Long = 0L
    private val userRequestedHostPickerState = mutableStateOf(false)
    private val remoteSessionReadyState = mutableStateOf(false)
    private val remoteDisconnectCardVisibleState = mutableStateOf(false)
    private val portalConfirmedAuthPageState = mutableStateOf(false)
    private val userDismissedMaskState = mutableStateOf(false)
    private val hasNetworkOnlineState = mutableStateOf(true)
    private val savedRemoteUrlState = mutableStateOf<String?>(null)
    private val autoReloadDiagState = mutableStateOf("count:0, last:none")
    private val startupDiagState = mutableStateOf("upgraded:false")
    private val hostPickerDiagState = mutableStateOf("idle")
    private var totalAutoReloads: Int = 0
    private var upgradedThisLaunch: Boolean = false
    private var lastActiveRemoteBaseId: String? = null

    private fun classifyTransport(caps: NetworkCapabilities?): String {
        if (caps == null) return ""
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WIFI"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "CELLULAR"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ETHERNET"
            else -> ""
        }
    }

    private var lastSyncedWebViewOnline: Boolean? = null

    private fun syncWebViewNetworkState(online: Boolean, force: Boolean = false) {
        hasNetworkOnlineState.value = online
        val wv = webViewRef ?: return
        val changed = lastSyncedWebViewOnline != online
        if (!force && !changed) return
        lastSyncedWebViewOnline = online
        try {
            wv.setNetworkAvailable(online)
            if (online) {
                wv.evaluateJavascript(
                    "try { window.dispatchEvent(new Event('online')); } catch(_) {}",
                    null
                )
            }
        } catch (_: Exception) {
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val handle = network.networkHandle
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val caps = try { cm?.getNetworkCapabilities(network) } catch (_: Exception) { null }
            val isValidated = caps != null &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            val transport = classifyTransport(caps)
            val prevHandle = activeNetworkHandle
            val hadPrevious = prevHandle != null
            val handleChanged = hadPrevious && prevHandle != handle
            val transportChanged = hadPrevious && activeTransportKind.isNotEmpty() && transport.isNotEmpty() && activeTransportKind != transport
            val isRealHandover = handleChanged || transportChanged
            val recoveredFromLoss = hadPrevious && networkWasLost
            if (isValidated) {
                activeNetworkHandle = handle
                if (transport.isNotEmpty()) activeTransportKind = transport
                networkWasLost = false
                mainHandler.post {
                    syncWebViewNetworkState(online = true, force = isRealHandover || recoveredFromLoss)
                }
                if (isRealHandover || recoveredFromLoss) {
                    mainHandler.post { triggerNetworkRecovery(isIpHandover = isRealHandover) }
                }
            }
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
            val handle = network.networkHandle
            val isValidated =
                networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            if (!isValidated) return
            val transport = classifyTransport(networkCapabilities)
            val prevHandle = activeNetworkHandle
            val hadPrevious = prevHandle != null
            val handleChanged = hadPrevious && prevHandle != handle
            val transportChanged = hadPrevious && activeTransportKind.isNotEmpty() && transport.isNotEmpty() && activeTransportKind != transport
            val isRealHandover = handleChanged || transportChanged
            val recoveredFromLoss = hadPrevious && networkWasLost
            activeNetworkHandle = handle
            if (transport.isNotEmpty()) activeTransportKind = transport
            networkWasLost = false
            mainHandler.post {
                syncWebViewNetworkState(online = true, force = isRealHandover || recoveredFromLoss)
            }
            if (isRealHandover || recoveredFromLoss) {
                mainHandler.post { triggerNetworkRecovery(isIpHandover = isRealHandover) }
            }
        }

        override fun onLost(network: Network) {
            if (activeNetworkHandle == null || activeNetworkHandle == network.networkHandle) {
                networkWasLost = true
                mainHandler.post { syncWebViewNetworkState(online = hasValidatedInternet()) }
            }
        }
    }

    private fun isHostPickerUrl(url: String?): Boolean {
        return AntigravityConfig.isHostPickerPortalUrl(url)
    }

    private fun updateSavedRemoteUrl(prefs: AppPreferences, url: String) {
        if (AntigravityConfig.isRemoteInstanceUrl(url)) {
            prefs.setLastVisitedUrl(url)
            savedRemoteUrlState.value = url
        }
    }

    private fun switchToInstanceSelector() {
        userRequestedHostPickerState.value = true
        remoteSessionReadyState.value = false
        remoteDisconnectCardVisibleState.value = false
        portalConfirmedAuthPageState.value = false
        consecutiveOfflineHostPickerTicks = 0
        consecutiveOnlineAutoSelectTicks = 0
        clearPendingWatchdogRunnables()
        clearPendingHostPickerRunnables()
        pendingDelayedReloadRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingDelayedReloadRunnable = null
        pendingDirectRemoteRestoreRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingDirectRemoteRestoreRunnable = null
        val wv = webViewRef ?: return
        wv.evaluateJavascript(
            "try { window.sessionStorage && window.sessionStorage.removeItem('__agyRecoverChat'); } catch (_) {}",
            null
        )
        if (!isHostPickerUrl(wv.url)) {
            wv.loadUrl(AntigravityConfig.OFFICIAL_PORTAL_URL)
        }
    }

    private val foregroundMonitorRunnable = object : Runnable {
        override fun run() {
            foregroundMonitorScheduled = false
            if (!isActivityResumed) return
            val wv = webViewRef
            val curUrl = wv?.url ?: ""
            val isFastPollMode = !remoteSessionReadyState.value ||
                remoteDisconnectCardVisibleState.value ||
                isHostPickerUrl(curUrl)
            if (wv != null && hasValidatedInternet()) {
                if (AntigravityConfig.isRemoteInstanceUrl(curUrl)) {
                    wv.evaluateJavascript(AntigravityConfig.buildCheckSessionHealthScript()) { raw ->
                        if (!isActivityResumed || webViewRef !== wv) return@evaluateJavascript
                        val st = raw?.trim()?.trim('"') ?: ""
                        when (st) {
                            "CARD_READY" -> {
                                healthyMonitorTicks = 0
                                remoteSessionReadyState.value = false
                                remoteDisconnectCardVisibleState.value = true
                            }
                            "ICE_STUCK", "TOAST_STUCK", "DEAD_SESSION" -> {
                                healthyMonitorTicks = 0
                                remoteSessionReadyState.value = false
                                attemptAutoReload(wv, "monitor_${st.lowercase()}")
                            }
                            "HEALTHY" -> {
                                remoteSessionReadyState.value = true
                                remoteDisconnectCardVisibleState.value = false
                                healthyMonitorTicks += 1
                                if (healthyMonitorTicks >= 2) {
                                    consecutiveAutoReloads = 0
                                    upgradedThisLaunch = false
                                    updateSavedRemoteUrl(AppPreferences(this@MainActivity), curUrl)
                                }
                            }
                            "TOO_EARLY", "BOOTING" -> {
                                healthyMonitorTicks = 0
                                if (!remoteSessionReadyState.value) {
                                    wv.evaluateJavascript(AntigravityConfig.buildCheckRemoteReadyOrCardScript()) readyCb@{ rRaw ->
                                        if (!isActivityResumed || webViewRef !== wv) return@readyCb
                                        val rSt = rRaw?.trim()?.trim('"') ?: ""
                                        if (rSt == "READY") {
                                            remoteSessionReadyState.value = true
                                            remoteDisconnectCardVisibleState.value = false
                                        } else if (rSt == "CARD") {
                                            remoteSessionReadyState.value = false
                                            remoteDisconnectCardVisibleState.value = true
                                        }
                                    }
                                }
                            }
                            else -> {
                                healthyMonitorTicks = 0
                            }
                        }
                    }
                } else if (isHostPickerUrl(curUrl)) {
                    healthyMonitorTicks = 0
                    remoteSessionReadyState.value = false
                    consecutiveOfflineHostPickerTicks = 0
                    consecutiveOnlineAutoSelectTicks = 0
                    hostPickerDiagState.value = "picker_idle"
                } else {
                    healthyMonitorTicks = 0
                }
            }
            if (isActivityResumed && !foregroundMonitorScheduled) {
                foregroundMonitorScheduled = true
                mainHandler.postDelayed(this, if (isFastPollMode) 2_500L else 4_500L)
            }
        }
    }

    private fun startForegroundSessionMonitor() {
        if (foregroundMonitorScheduled || !isActivityResumed) return
        foregroundMonitorScheduled = true
        mainHandler.postDelayed(foregroundMonitorRunnable, 3_500L)
    }

    private fun stopForegroundSessionMonitor() {
        mainHandler.removeCallbacks(foregroundMonitorRunnable)
        foregroundMonitorScheduled = false
        healthyMonitorTicks = 0
    }

    private val keepAliveHeartbeatRunnable = object : Runnable {
        override fun run() {
            keepAliveHeartbeatScheduled = false
            val wv = webViewRef
            val bgMs = if (!isActivityResumed && heartbeatBackgroundedAtMs > 0L) {
                (System.currentTimeMillis() - heartbeatBackgroundedAtMs).coerceAtLeast(0L)
            } else {
                0L
            }
            val action = HeartbeatPolicy.evaluate(
                keepAliveEnabled = keepAliveEnabledState.value,
                isActivityResumed = isActivityResumed,
                backgroundedForMs = bgMs,
                isUnmeteredNetwork = isUnmeteredOrWifiAvailable(),
                isPowerSaveMode = isDeviceInPowerSaveMode(),
                hasValidatedInternet = hasValidatedInternet(),
                isRemoteInstanceUrl = AntigravityConfig.isRemoteInstanceUrl(wv?.url)
            )
            when (action) {
                HeartbeatAction.PAUSE_AND_STOP_SERVICE -> {
                    stopKeepAliveHeartbeat()
                    if (ConnectionKeepAliveService.isRunning) {
                        ConnectionKeepAliveService.stop(this@MainActivity)
                    }
                    return
                }
                HeartbeatAction.PING -> {
                    wv?.evaluateJavascript(AntigravityConfig.buildKeepAliveHeartbeatScript(), null)
                }
                HeartbeatAction.SKIP_TICK -> {
                    // Wait for network or remote session without stopping service
                }
            }
            if (keepAliveEnabledState.value && !keepAliveHeartbeatScheduled) {
                keepAliveHeartbeatScheduled = true
                mainHandler.postDelayed(this, HeartbeatPolicy.HEARTBEAT_INTERVAL_MS)
            }
        }
    }

    private fun startKeepAliveHeartbeat() {
        if (keepAliveHeartbeatScheduled || !keepAliveEnabledState.value) return
        keepAliveHeartbeatScheduled = true
        mainHandler.postDelayed(keepAliveHeartbeatRunnable, HeartbeatPolicy.HEARTBEAT_INTERVAL_MS)
    }

    private fun stopKeepAliveHeartbeat() {
        mainHandler.removeCallbacks(keepAliveHeartbeatRunnable)
        keepAliveHeartbeatScheduled = false
    }

    private fun recreateWebView(reason: String) {
        clearPendingWatchdogRunnables()
        clearPendingHostPickerRunnables()
        pendingDelayedReloadRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingDelayedReloadRunnable = null
        pendingDirectRemoteRestoreRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingDirectRemoteRestoreRunnable = null
        remoteSessionReadyState.value = false
        remoteDisconnectCardVisibleState.value = false
        userDismissedMaskState.value = false
        autoReloadDiagState.value = "count:$totalAutoReloads, last:${reason}_recreate"
        val oldWv = webViewRef
        teardownWebView(oldWv)
        webViewGenerationState.intValue += 1
    }

    private fun performForceReconnect() {
        val wv = webViewRef ?: return
        consecutiveAutoReloads = 0
        lastAutoReloadAtMs = 0L
        clearPendingWatchdogRunnables()
        pendingDelayedReloadRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingDelayedReloadRunnable = null
        pendingDirectRemoteRestoreRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingDirectRemoteRestoreRunnable = null
        val curUrl = wv.url ?: ""
        if (curUrl.contains("/r/")) {
            prewarmUrl(curUrl)
            wv.evaluateJavascript(AntigravityConfig.buildCheckDisconnectedOverlayScript()) { raw ->
                if (webViewRef !== wv) return@evaluateJavascript
                val state = raw?.trim()?.trim('"') ?: "CLEAR"
                if (state.startsWith("CARD") || !remoteSessionReadyState.value) {
                    wv.evaluateJavascript(AntigravityConfig.buildPrepareDirectRemoteReloadScript()) {
                        if (webViewRef === wv) {
                            recreateWebView("manual")
                        }
                    }
                } else {
                    wv.evaluateJavascript(
                        AntigravityConfig.buildFastReconnectScript(
                            idleMs = 60_000L,
                            networkChanged = true,
                            force = true
                        ),
                        null
                    )
                    wv.evaluateJavascript(AntigravityConfig.buildScrollRecoveryScript("manual_reconnect"), null)
                    wv.evaluateJavascript(AntigravityConfig.buildProbeRemoteAfterHandoverScript(3_500L)) { probeRaw ->
                        val pStat = probeRaw?.trim()?.trim('"') ?: ""
                        if (pStat == "DEAD_NOW" || pStat == "DISCONNECTED_NOW") {
                            attemptAutoReload(wv, "manual_probe_$pStat")
                        }
                    }
                    scheduleDisconnectedOverlayWatchdog(wv)
                }
            }
        } else {
            val savedRemote = savedRemoteUrlState.value ?: AppPreferences(this).getLastVisitedUrl()
            if (AntigravityConfig.isRemoteInstanceUrl(savedRemote)) {
                userRequestedHostPickerState.value = false
                remoteSessionReadyState.value = false
                portalConfirmedAuthPageState.value = false
                lastDirectRemoteRestoreAtMs = System.currentTimeMillis()
                prewarmUrl(savedRemote)
                wv.loadUrl(savedRemote!!)
                scheduleDisconnectedOverlayWatchdog(wv)
            } else {
                prewarmUrl(curUrl)
                wv.evaluateJavascript(
                    AntigravityConfig.buildFastReconnectScript(
                        idleMs = 60_000L,
                        networkChanged = true,
                        force = true
                    ),
                    null
                )
                scheduleHostPickerColdStartWatchdog(wv)
            }
        }
    }

    private fun attemptAutoReload(webView: WebView, reason: String) {
        val now = System.currentTimeMillis()
        if (!isActivityResumed || webViewRef !== webView || !hasValidatedInternet()) return
        val minCooldownMs = when (consecutiveAutoReloads) {
            0 -> 4_500L
            1 -> 7_500L
            2 -> 12_000L
            3 -> 18_000L
            else -> 25_000L
        }
        if (now - lastAutoReloadAtMs < minCooldownMs) return
        lastAutoReloadAtMs = now
        consecutiveAutoReloads += 1
        totalAutoReloads += 1
        healthyMonitorTicks = 0
        autoReloadDiagState.value = "count:$totalAutoReloads, last:$reason"
        clearPendingWatchdogRunnables()

        val savedRemote = savedRemoteUrlState.value ?: AppPreferences(this).getLastVisitedUrl()
        if (!userRequestedHostPickerState.value && AntigravityConfig.isRemoteInstanceUrl(savedRemote)) {
            remoteSessionReadyState.value = false
        }

        val graceDelayMs = if (reason == "watchdog_overlay" && consecutiveAutoReloads == 1 && upgradedThisLaunch) {
            1_000L
        } else {
            0L
        }
        val maskShowing = AntigravityConfig.shouldMaskRemoteRecoveryOverlay(
            currentUrl = webView.url,
            savedRemoteUrl = savedRemote,
            userRequestedHostPicker = userRequestedHostPickerState.value,
            remoteSessionReady = remoteSessionReadyState.value,
            remoteDisconnectCardVisible = remoteDisconnectCardVisibleState.value,
            portalConfirmedAuthPage = portalConfirmedAuthPageState.value,
            hasConnectionError = false,
            userDismissedMask = userDismissedMaskState.value
        )
        if (!maskShowing) {
            Toast.makeText(
                this,
                if (upgradedThisLaunch && graceDelayMs > 0L) "Reconnecting after update..." else "Reconnecting to Antigravity...",
                Toast.LENGTH_SHORT
            ).show()
        }
        val reloadDirect = {
            webView.evaluateJavascript(AntigravityConfig.buildPrepareDirectRemoteReloadScript()) {
                if (isActivityResumed && webViewRef === webView && hasValidatedInternet()) {
                    if (consecutiveAutoReloads >= 2) {
                        recreateWebView(reason)
                    } else {
                        webView.reload()
                        scheduleDisconnectedOverlayWatchdog(webView)
                    }
                }
            }
        }
        if (graceDelayMs > 0L) {
            pendingDelayedReloadRunnable?.let { mainHandler.removeCallbacks(it) }
            val delayedReload = Runnable {
                pendingDelayedReloadRunnable = null
                if (isActivityResumed && webViewRef === webView && hasValidatedInternet()) {
                    webView.evaluateJavascript(AntigravityConfig.buildCheckDisconnectedOverlayScript()) { raw ->
                        val state = raw?.trim()?.trim('"') ?: "CLEAR"
                        if (state != "CLEAR" && isActivityResumed && webViewRef === webView && hasValidatedInternet()) {
                            reloadDirect()
                        }
                    }
                }
            }
            pendingDelayedReloadRunnable = delayedReload
            mainHandler.postDelayed(delayedReload, graceDelayMs)
        } else {
            reloadDirect()
        }
    }

    private fun triggerNetworkRecovery(isIpHandover: Boolean) {
        if (!isActivityResumed) {
            if (isIpHandover) {
                networkChangedWhilePaused = true
            }
            return
        }
        pendingNetworkRecoveryRunnable?.let { mainHandler.removeCallbacks(it) }
        val task = Runnable {
            pendingNetworkRecoveryRunnable = null
            if (!isActivityResumed || !hasValidatedInternet()) return@Runnable
            val wv = webViewRef ?: return@Runnable
            wv.evaluateJavascript(
                AntigravityConfig.buildFastReconnectScript(
                    idleMs = 15_000L,
                    networkChanged = isIpHandover
                ),
                null
            )
            if (isIpHandover) {
                wv.evaluateJavascript(AntigravityConfig.buildProbeRemoteAfterHandoverScript(5_000L)) { raw ->
                    val status = raw?.trim()?.trim('"') ?: ""
                    if (status == "DEAD_NOW" || status == "DISCONNECTED_NOW") {
                        attemptAutoReload(wv, "handover_$status")
                    }
                }
            }
            scheduleDisconnectedOverlayWatchdog(wv)
        }
        pendingNetworkRecoveryRunnable = task
        mainHandler.postDelayed(task, 1_200L)
    }

    private val fileChooserLauncher: ActivityResultLauncher<Intent> =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            handleFileChooserResult(result)
        }

    private val runtimePermissionsLauncher: ActivityResultLauncher<Array<String>> =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
            val request = pendingWebPermissionRequest
            pendingWebPermissionRequest = null
            if (request != null) {
                val allowedResources = request.resources.filter { resource ->
                    when (resource) {
                        PermissionRequest.RESOURCE_AUDIO_CAPTURE ->
                            grants[Manifest.permission.RECORD_AUDIO] == true ||
                                ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
                                PackageManager.PERMISSION_GRANTED
                        PermissionRequest.RESOURCE_VIDEO_CAPTURE ->
                            grants[Manifest.permission.CAMERA] == true ||
                                ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
                                PackageManager.PERMISSION_GRANTED
                        else -> true
                    }
                }.toTypedArray()
                if (allowedResources.isNotEmpty()) {
                    request.grant(allowedResources)
                } else {
                    request.deny()
                }
            }
        }

    private val notificationPermissionLauncher: ActivityResultLauncher<String> =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            // Non-blocking: Keep-Alive service can still run cleanly regardless of grant
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)

        val prefs = AppPreferences(this)
        upgradedThisLaunch = performStartupCacheMaintenance(prefs)
        val initialSavedRemote = prefs.getLastVisitedUrl()
        savedRemoteUrlState.value = initialSavedRemote
        hasNetworkOnlineState.value = hasValidatedInternet()
        val initialUrl = AntigravityConfig.resolveInitialLaunchUrl(
            deepLinkUrlState.value,
            initialSavedRemote
        )
        prewarmUrl(initialUrl)

        registerNetworkObserver()

        if (prefs.isBiometricLockEnabled() && BiometricLockManager.canAuthenticate(this)) {
            isAppLockedState.value = true
        }
        updatePrivacyScreenFlag(prefs.isPrivacyScreenSecureEnabled())

        val initialKeepAlive = prefs.isKeepAliveEnabled()
        keepAliveEnabledState.value = initialKeepAlive
        if (initialKeepAlive) {
            requestNotificationPermissionIfNeeded()
            ConnectionKeepAliveService.start(this)
            startKeepAliveHeartbeat()
        } else {
            if (ConnectionKeepAliveService.isRunning) {
                ConnectionKeepAliveService.stop(this)
            }
            if (prefs.isBackgroundAlertsEnabled()) {
                requestNotificationPermissionIfNeeded()
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isAppLockedState.value) {
                    moveTaskToBack(true)
                    return
                }
                val wv = webViewRef
                val maskUp = AntigravityConfig.shouldMaskRemoteRecoveryOverlay(
                    currentUrl = wv?.url ?: savedRemoteUrlState.value,
                    savedRemoteUrl = savedRemoteUrlState.value,
                    userRequestedHostPicker = userRequestedHostPickerState.value,
                    remoteSessionReady = remoteSessionReadyState.value,
                    remoteDisconnectCardVisible = remoteDisconnectCardVisibleState.value,
                    portalConfirmedAuthPage = portalConfirmedAuthPageState.value,
                    hasConnectionError = false,
                    userDismissedMask = userDismissedMaskState.value
                )
                if (maskUp) {
                    moveTaskToBack(true)
                } else if (wv != null && wv.canGoBack()) {
                    wv.goBack()
                } else {
                    moveTaskToBack(true)
                }
            }
        })

        setContent {
            val isDarkTheme =
                (LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES
            val colorScheme =
                if (isDarkTheme) AntigravityDarkColorScheme else AntigravityLightColorScheme
            val view = LocalView.current
            if (!view.isInEditMode) {
                LaunchedEffect(isDarkTheme) {
                    val activityWindow = this@MainActivity.window
                    activityWindow.statusBarColor = colorScheme.background.toArgb()
                    activityWindow.navigationBarColor = colorScheme.background.toArgb()
                    val insetsController =
                        WindowCompat.getInsetsController(activityWindow, view)
                    insetsController.isAppearanceLightStatusBars = !isDarkTheme
                    insetsController.isAppearanceLightNavigationBars = !isDarkTheme
                }
            }

            MaterialTheme(colorScheme = colorScheme) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AntigravityRemoteScreen(
                        isDarkTheme = isDarkTheme,
                        deepLinkUrl = deepLinkUrlState.value,
                        onConsumeDeepLinkUrl = { deepLinkUrlState.value = null },
                        pendingChatNav = pendingChatNavState.value,
                        onConsumePendingChatNav = { pendingChatNavState.value = null },
                        sharedPrompt = incomingSharePromptState.value,
                        onConsumeSharedPrompt = { incomingSharePromptState.value = null },
                        usageRefreshTick = usageRefreshTickState.intValue,
                        webViewGeneration = webViewGenerationState.intValue,
                        onBumpWebViewGeneration = { webViewGenerationState.intValue += 1 },
                        keepAliveSynced = keepAliveEnabledState.value,
                        onKeepAliveChanged = { enabled ->
                            keepAliveEnabledState.value = enabled
                            if (enabled) {
                                requestNotificationPermissionIfNeeded()
                                startKeepAliveHeartbeat()
                            } else {
                                stopKeepAliveHeartbeat()
                            }
                        },
                        onWebViewCreated = { wv, scriptHandlers ->
                            webViewRef = wv
                            docStartScriptHandlers = scriptHandlers
                            // Reference handlers explicitly so R8 retains addDocumentStartJavaScript
                            docStartScriptHandlers.forEach { it.hashCode() }
                        },
                        onWebViewDestroyed = { wv ->
                            teardownWebView(wv)
                        },
                        onShowFileChooser = { callback, params ->
                            launchFileChooser(callback, params)
                        },
                        onWebPermissionRequest = { req ->
                            handleWebPermissionRequest(req)
                        },
                        onToggleKeepScreenOn = { keepOn ->
                            updateKeepScreenOnFlag(keepOn)
                        },
                        onTogglePrivacySecure = { secure ->
                            updatePrivacyScreenFlag(secure)
                        },
                        onRequestNotificationPermission = {
                            requestNotificationPermissionIfNeeded()
                        },
                        onAgentEvent = { eventType, message ->
                            SessionAlertNotifier.notifyEvent(
                                context = this@MainActivity,
                                eventType = eventType,
                                rawMessage = message,
                                isAppInForeground = isActivityResumed,
                                alertsEnabled = prefs.isBackgroundAlertsEnabled()
                            )
                        },
                        onActiveUrlChanged = { url ->
                            if (AntigravityConfig.isRemoteInstanceUrl(url)) {
                                userRequestedHostPickerState.value = false
                                portalConfirmedAuthPageState.value = false
                                consecutiveOfflineHostPickerTicks = 0
                                consecutiveOnlineAutoSelectTicks = 0
                                pendingDirectRemoteRestoreRunnable?.let { mainHandler.removeCallbacks(it) }
                                pendingDirectRemoteRestoreRunnable = null
                                updateSavedRemoteUrl(prefs, url)
                                clearPendingHostPickerRunnables()
                                val baseId = AntigravityConfig.extractRemoteBaseInstanceId(url)
                                val sameReadyInstance = baseId.isNotEmpty() &&
                                    baseId == lastActiveRemoteBaseId &&
                                    remoteSessionReadyState.value
                                if (baseId.isNotEmpty()) {
                                    lastActiveRemoteBaseId = baseId
                                }
                                if (!sameReadyInstance) {
                                    webViewRef?.let { wv -> scheduleDisconnectedOverlayWatchdog(wv) }
                                }
                            } else if (isHostPickerUrl(url)) {
                                consecutiveAutoReloads = 0
                                remoteSessionReadyState.value = false
                                remoteDisconnectCardVisibleState.value = false
                                portalConfirmedAuthPageState.value = false
                                clearPendingHostPickerRunnables()
                                pendingDirectRemoteRestoreRunnable?.let { mainHandler.removeCallbacks(it) }
                                pendingDirectRemoteRestoreRunnable = null
                                hostPickerDiagState.value = "picker_open"
                            } else {
                                remoteSessionReadyState.value = false
                                remoteDisconnectCardVisibleState.value = false
                            }
                        },
                        onPageNavigationStarted = {
                            remoteSessionReadyState.value = false
                            portalConfirmedAuthPageState.value = false
                        },
                        onHostPickerPageLoaded = { wv ->
                            scheduleHostPickerColdStartWatchdog(wv)
                        },
                        onUserRequestedHostPicker = {
                            userRequestedHostPickerState.value = true
                            remoteSessionReadyState.value = false
                            remoteDisconnectCardVisibleState.value = false
                            portalConfirmedAuthPageState.value = false
                            clearPendingWatchdogRunnables()
                            clearPendingHostPickerRunnables()
                            clearPendingRecoveryRunnables()
                            pendingDelayedReloadRunnable?.let { mainHandler.removeCallbacks(it) }
                            pendingDelayedReloadRunnable = null
                            pendingDirectRemoteRestoreRunnable?.let { mainHandler.removeCallbacks(it) }
                            pendingDirectRemoteRestoreRunnable = null
                        },
                        onDisconnectCardStateChanged = { visible ->
                            remoteDisconnectCardVisibleState.value = visible
                            if (visible) {
                                remoteSessionReadyState.value = false
                            }
                        },
                        onRemoteReadyConfirmed = {
                            remoteSessionReadyState.value = true
                            remoteDisconnectCardVisibleState.value = false
                        },
                        onRemoteSessionStuck = { reason ->
                            remoteSessionReadyState.value = false
                            webViewRef?.let { wv -> attemptAutoReload(wv, reason) }
                        },
                        onRemoteSessionHealthy = {
                            val cur = webViewRef?.url ?: ""
                            if (AntigravityConfig.isRemoteInstanceUrl(cur)) {
                                userRequestedHostPickerState.value = false
                                userDismissedMaskState.value = false
                                remoteSessionReadyState.value = true
                                remoteDisconnectCardVisibleState.value = false
                                portalConfirmedAuthPageState.value = false
                                consecutiveOfflineHostPickerTicks = 0
                                consecutiveOnlineAutoSelectTicks = 0
                                updateSavedRemoteUrl(prefs, cur)
                                consecutiveAutoReloads = 0
                                upgradedThisLaunch = false
                                clearPendingWatchdogRunnables()
                                clearPendingHostPickerRunnables()
                                pendingDelayedReloadRunnable?.let { mainHandler.removeCallbacks(it) }
                                pendingDelayedReloadRunnable = null
                            }
                        },
                        onForceReconnect = {
                            userDismissedMaskState.value = false
                            performForceReconnect()
                        },
                        onRestartAppProcess = {
                            userDismissedMaskState.value = false
                            recreateWebView("menu")
                        },
                        onSwitchInstance = {
                            userDismissedMaskState.value = false
                            switchToInstanceSelector()
                        },
                        onDismissMask = {
                            userDismissedMaskState.value = true
                        },
                        savedRemoteUrl = savedRemoteUrlState.value,
                        userRequestedHostPicker = userRequestedHostPickerState.value,
                        remoteSessionReady = remoteSessionReadyState.value,
                        remoteDisconnectCardVisible = remoteDisconnectCardVisibleState.value,
                        portalConfirmedAuthPage = portalConfirmedAuthPageState.value,
                        userDismissedMask = userDismissedMaskState.value,
                        hasNetworkOnline = hasNetworkOnlineState.value,
                        autoReloadDiag = autoReloadDiagState.value,
                        startupDiag = startupDiagState.value,
                        hostPickerDiag = hostPickerDiagState.value
                    )

                    if (isAppLockedState.value) {
                        Surface(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(100f),
                            color = colorScheme.background
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(32.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Antigravity 已锁定",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = colorScheme.onBackground,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "请验证指纹、面容或设备锁屏密码以继续",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                Button(
                                    onClick = { triggerBiometricUnlock() }
                                ) {
                                    Text("立即解锁")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        val prefs = AppPreferences(this)
        if (prefs.isBiometricLockEnabled() && BiometricLockManager.canAuthenticate(this)) {
            val awayMs = if (lastStoppedAtMs > 0L) System.currentTimeMillis() - lastStoppedAtMs else 0L
            if (isAppLockedState.value || awayMs >= 15_000L) {
                isAppLockedState.value = true
                mainHandler.post { triggerBiometricUnlock() }
            }
        }
        webViewRef?.let { wv ->
            wv.onResume()
            wv.resumeTimers()
        }
    }

    private fun triggerBiometricUnlock() {
        if (!isAppLockedState.value || biometricPromptInFlight || isFinishing || isDestroyed) return
        if (!BiometricLockManager.canAuthenticate(this)) {
            isAppLockedState.value = false
            return
        }
        biometricPromptInFlight = true
        BiometricLockManager.authenticate(
            activity = this,
            onSuccess = {
                biometricPromptInFlight = false
                isAppLockedState.value = false
                lastStoppedAtMs = 0L
            },
            onError = { _ ->
                biometricPromptInFlight = false
            }
        )
    }

    override fun onPause() {
        super.onPause()
        isActivityResumed = false
        val nowMs = System.currentTimeMillis()
        lastPauseTimestampMs = nowMs
        heartbeatBackgroundedAtMs = nowMs
        stopForegroundSessionMonitor()
        clearPendingWatchdogRunnables()
        clearPendingHostPickerRunnables()
        pendingDelayedReloadRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingDelayedReloadRunnable = null
        pendingDirectRemoteRestoreRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingDirectRemoteRestoreRunnable = null
    }

    override fun onStop() {
        super.onStop()
        lastStoppedAtMs = System.currentTimeMillis()
        CookieManager.getInstance().flush()
        if (!AppPreferences(this).isKeepAliveEnabled()) {
            webViewRef?.onPause()
        }
    }

    override fun onResume() {
        super.onResume()
        isActivityResumed = true
        heartbeatBackgroundedAtMs = 0L
        syncWebViewNetworkState(online = hasValidatedInternet(), force = true)
        startForegroundSessionMonitor()

        val prefs = AppPreferences(this)
        val keepAlive = prefs.isKeepAliveEnabled()
        keepAliveEnabledState.value = keepAlive
        if (keepAlive) {
            if (!ConnectionKeepAliveService.isRunning) {
                ConnectionKeepAliveService.start(this)
            }
            startKeepAliveHeartbeat()
        } else {
            stopKeepAliveHeartbeat()
            if (ConnectionKeepAliveService.isRunning) {
                ConnectionKeepAliveService.stop(this)
            }
        }

        val pausedAt = lastPauseTimestampMs
        lastPauseTimestampMs = 0L
        val idleMs = if (pausedAt > 0L) System.currentTimeMillis() - pausedAt else 0L
        val netChanged = networkChangedWhilePaused
        networkChangedWhilePaused = false
        val recentlyDeepLinkLoaded = System.currentTimeMillis() - lastDeepLinkLoadAtMs < 2500L

        val wv = webViewRef ?: return
        wv.onResume()
        wv.resumeTimers()
        wv.invalidate()
        wv.postDelayed({
            if (isActivityResumed && webViewRef === wv) {
                wv.invalidate()
                wv.evaluateJavascript("window.__agyRepaintNudge && window.__agyRepaintNudge();", null)
            }
        }, 80L)
        if (idleMs >= 5_000L) {
            wv.requestLayout()
            scheduleScrollRecovery(wv, "resume")
        }

        if (!recentlyDeepLinkLoaded && pausedAt > 0L && (netChanged || idleMs >= 15_000L)) {
            if (isHostPickerUrl(wv.url)) {
                scheduleHostPickerColdStartWatchdog(wv)
            } else {
                scheduleDisconnectedOverlayWatchdog(wv)
            }
        }

        val isLongIdle = idleMs > 60_000L || (netChanged && idleMs > 10_000L)
        if (!recentlyDeepLinkLoaded && isLongIdle && hasValidatedInternet()) {
            usageRefreshTickState.intValue += 1
            wv.post {
                wv.evaluateJavascript(AntigravityConfig.buildCheckDeadRemoteSessionScript()) { raw ->
                    val state = raw?.trim()?.trim('"') ?: "ALIVE"
                    if (state == "DEAD_SESSION") {
                        attemptAutoReload(wv, "resume_dead")
                    }
                }
            }
        }

        if (!recentlyDeepLinkLoaded && (netChanged || idleMs > 60_000L)) {
            wv.post {
                wv.evaluateJavascript(
                    AntigravityConfig.buildFastReconnectScript(
                        idleMs = idleMs,
                        networkChanged = netChanged
                    ),
                    null
                )
                if (netChanged && hasValidatedInternet()) {
                    wv.evaluateJavascript(AntigravityConfig.buildProbeRemoteAfterHandoverScript(5_000L)) { raw ->
                        val status = raw?.trim()?.trim('"') ?: ""
                        if (status == "DEAD_NOW" || status == "DISCONNECTED_NOW") {
                            attemptAutoReload(wv, "resume_handover_$status")
                        }
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        val wv = webViewRef ?: return
        wv.invalidate()
        wv.evaluateJavascript("window.__agyRepaintNudge && window.__agyRepaintNudge();", null)
    }

    private fun teardownWebView(wv: WebView?) {
        if (wv == null) return
        if (webViewRef === wv) {
            docStartScriptHandlers.forEach { handler ->
                runCatching { handler.remove() }
            }
            docStartScriptHandlers = emptyList()
            webViewRef = null
        }
        runCatching { wv.removeJavascriptInterface("AntigravityBridge") }
        runCatching { wv.handler?.removeCallbacksAndMessages(null) }
        runCatching { (wv.parent as? ViewGroup)?.removeView(wv) }
        runCatching { wv.stopLoading() }
        runCatching { wv.destroy() }
    }

    override fun onDestroy() {
        stopForegroundSessionMonitor()
        stopKeepAliveHeartbeat()
        clearPendingRecoveryRunnables()
        clearPendingWatchdogRunnables()
        clearPendingHostPickerRunnables()
        pendingDelayedReloadRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingDelayedReloadRunnable = null
        pendingDirectRemoteRestoreRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingDirectRemoteRestoreRunnable = null
        pendingNetworkRecoveryRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingNetworkRecoveryRunnable = null
        if (networkCallbackRegistered) {
            try {
                val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                cm?.unregisterNetworkCallback(networkCallback)
            } catch (_: Exception) {
            }
            networkCallbackRegistered = false
        }
        pendingWebPermissionRequest?.let { runCatching { it.deny() } }
        pendingWebPermissionRequest = null
        fileUploadCallback?.onReceiveValue(null)
        fileUploadCallback = null
        cameraPhotoUri = null
        cameraPhotoFile = null
        teardownWebView(webViewRef)
        super.onDestroy()
    }

    private fun registerNetworkObserver() {
        if (networkCallbackRegistered) return
        try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            cm.registerDefaultNetworkCallback(networkCallback)
            networkCallbackRegistered = true
        } catch (_: Exception) {
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                try {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun clearPendingRecoveryRunnables() {
        for (runnable in pendingRecoveryRunnables) {
            mainHandler.removeCallbacks(runnable)
        }
        pendingRecoveryRunnables.clear()
    }

    @Suppress("DEPRECATION")
    private fun hasValidatedInternet(): Boolean {
        return try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val active = cm.activeNetwork
            val activeCaps = active?.let { cm.getNetworkCapabilities(it) }
            if (activeCaps != null &&
                activeCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                activeCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            ) {
                return true
            }
            for (net in cm.allNetworks) {
                val caps = cm.getNetworkCapabilities(net) ?: continue
                if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                ) {
                    return true
                }
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun isUnmeteredOrWifiAvailable(): Boolean {
        return try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val active = cm.activeNetwork
            val activeCaps = active?.let { cm.getNetworkCapabilities(it) }
            if (activeCaps != null &&
                activeCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
            ) {
                return true
            }
            // VPN-safe fallback: check whether any validated Wi-Fi/Ethernet network is up behind Tailscale
            for (net in cm.allNetworks) {
                val caps = cm.getNetworkCapabilities(net) ?: continue
                if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) &&
                    (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
                ) {
                    return true
                }
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    private fun isDeviceInPowerSaveMode(): Boolean {
        return try {
            val pm = getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
            pm?.isPowerSaveMode == true
        } catch (_: Exception) {
            false
        }
    }

    private fun clearPendingWatchdogRunnables() {
        for (runnable in pendingWatchdogRunnables) {
            mainHandler.removeCallbacks(runnable)
        }
        pendingWatchdogRunnables.clear()
    }

    private fun clearPendingHostPickerRunnables() {
        for (runnable in pendingHostPickerRunnables) {
            mainHandler.removeCallbacks(runnable)
        }
        pendingHostPickerRunnables.clear()
    }

    @Suppress("UNUSED_PARAMETER")
    private fun scheduleHostPickerColdStartWatchdog(webView: WebView) {
        clearPendingHostPickerRunnables()
        upgradedThisLaunch = false
    }

    private fun scheduleDisconnectedOverlayWatchdog(webView: WebView) {
        clearPendingWatchdogRunnables()
        val checkScript = AntigravityConfig.buildCheckDisconnectedOverlayScript()
        val deadScript = AntigravityConfig.buildCheckDeadRemoteSessionScript()
        val triggerSafeReload = { reason: String ->
            attemptAutoReload(webView, reason)
        }
        val reloadIfStuck = { allowToastReload: Boolean ->
            if (isActivityResumed && webViewRef === webView && hasValidatedInternet()) {
                webView.evaluateJavascript(checkScript) { raw ->
                    val state = raw?.trim()?.trim('"') ?: "CLEAR"
                    if (allowToastReload && state == "TOAST") {
                        triggerSafeReload("watchdog_overlay")
                    } else if (state == "CLEAR") {
                        webView.evaluateJavascript(deadScript) { deadRaw ->
                            val deadState = deadRaw?.trim()?.trim('"') ?: "ALIVE"
                            if (deadState == "DEAD_SESSION") {
                                triggerSafeReload("watchdog_dead")
                            }
                        }
                    }
                }
            }
        }
        val pass1 = Runnable {
            if (!isActivityResumed || webViewRef !== webView || !hasValidatedInternet()) {
                return@Runnable
            }
            webView.evaluateJavascript(checkScript) { raw ->
                val state = raw?.trim()?.trim('"') ?: "CLEAR"
                if (state == "CARD" && isActivityResumed && webViewRef === webView && hasValidatedInternet()) {
                    webView.evaluateJavascript(
                        AntigravityConfig.buildFastReconnectScript(
                            idleMs = 15_000L,
                            networkChanged = false,
                            force = false
                        ),
                        null
                    )
                }
            }
        }
        val pass2 = Runnable { reloadIfStuck(false) }
        val pass3 = Runnable { reloadIfStuck(true) }
        val pass4 = Runnable { reloadIfStuck(true) }
        val pass5 = Runnable { reloadIfStuck(true) }
        pendingWatchdogRunnables.add(pass1)
        pendingWatchdogRunnables.add(pass2)
        pendingWatchdogRunnables.add(pass3)
        pendingWatchdogRunnables.add(pass4)
        pendingWatchdogRunnables.add(pass5)
        mainHandler.postDelayed(pass1, 4_000L)
        mainHandler.postDelayed(pass2, 9_000L)
        mainHandler.postDelayed(pass3, 16_000L)
        mainHandler.postDelayed(pass4, 24_000L)
        mainHandler.postDelayed(pass5, 34_000L)
    }

    private fun scheduleScrollRecovery(webView: WebView, reason: String) {
        clearPendingRecoveryRunnables()
        val script = AntigravityConfig.buildScrollRecoveryScript(reason)
        val firstPass = Runnable {
            if (webViewRef === webView) {
                webView.requestLayout()
                webView.evaluateJavascript(script, null)
            }
        }
        val secondPass = Runnable {
            if (webViewRef === webView) {
                webView.evaluateJavascript(script, null)
            }
        }
        pendingRecoveryRunnables.add(firstPass)
        pendingRecoveryRunnables.add(secondPass)
        mainHandler.postDelayed(firstPass, 120L)
        mainHandler.postDelayed(secondPass, 450L)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val action = intent?.action ?: return
        when (action) {
            Intent.ACTION_SEND -> {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (!sharedText.isNullOrBlank()) {
                    incomingSharePromptState.value = sharedText
                }
            }
            Intent.ACTION_VIEW -> {
                val dataString = intent.dataString ?: return
                val uri = Uri.parse(dataString)
                val host = uri.host?.lowercase() ?: ""
                if (uri.scheme.equals("https", ignoreCase = true) &&
                    (host == "antigravity.google.com" || host == "antigravity.google" || host.endsWith(".antigravity.google.com"))
                ) {
                    val chatId = uri.getQueryParameter("agy_open_chat")?.trim()
                    if (!chatId.isNullOrEmpty()) {
                        val hostName = uri.getQueryParameter("agy_host")?.trim()?.ifEmpty { null }
                        val wv = webViewRef
                        if (wv != null) {
                            wv.onResume()
                            wv.resumeTimers()
                            wv.post {
                                wv.evaluateJavascript(
                                    AntigravityConfig.buildOpenConversationScript(chatId, hostName)
                                ) { rawResult ->
                                    if (rawResult == null || rawResult.contains("NOT_READY")) {
                                        pendingChatNavState.value = PendingChatNavigation(
                                            conversationId = chatId,
                                            hostName = hostName,
                                            requestId = System.currentTimeMillis()
                                        )
                                    }
                                }
                            }
                        } else {
                            pendingChatNavState.value = PendingChatNavigation(
                                conversationId = chatId,
                                hostName = hostName,
                                requestId = System.currentTimeMillis()
                            )
                        }
                        return
                    }

                    val wv = webViewRef
                    if (wv != null) {
                        wv.onResume()
                        wv.resumeTimers()
                        wv.post {
                            wv.evaluateJavascript(
                                AntigravityConfig.buildInPlaceRouteScript(dataString)
                            ) { rawResult ->
                                if (rawResult != null &&
                                    (rawResult.contains("ALREADY_OPEN") || rawResult.contains("NAVIGATED_IN_PLACE"))
                                ) {
                                    return@evaluateJavascript
                                }
                                deepLinkUrlState.value = dataString
                                lastDeepLinkLoadAtMs = System.currentTimeMillis()
                                if (webViewRef === wv) {
                                    wv.loadUrl(dataString)
                                }
                            }
                        }
                    } else {
                        deepLinkUrlState.value = dataString
                        lastDeepLinkLoadAtMs = System.currentTimeMillis()
                    }
                }
            }
        }
    }

    private fun handleWebPermissionRequest(request: PermissionRequest) {
        val neededPermissions = mutableListOf<String>()
        for (resource in request.resources) {
            if (resource == PermissionRequest.RESOURCE_AUDIO_CAPTURE &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                neededPermissions.add(Manifest.permission.RECORD_AUDIO)
            }
            if (resource == PermissionRequest.RESOURCE_VIDEO_CAPTURE &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                neededPermissions.add(Manifest.permission.CAMERA)
            }
        }
        if (neededPermissions.isEmpty()) {
            request.grant(request.resources)
        } else {
            pendingWebPermissionRequest?.let { runCatching { it.deny() } }
            pendingWebPermissionRequest = request
            runtimePermissionsLauncher.launch(neededPermissions.toTypedArray())
        }
    }

    private fun launchFileChooser(
        callback: ValueCallback<Array<Uri>>,
        fileChooserParams: WebChromeClient.FileChooserParams?
    ): Boolean {
        fileUploadCallback?.onReceiveValue(null)
        fileUploadCallback = callback

        return try {
            val captureIntent: Intent? = try {
                val photoFile = File.createTempFile(
                    "agy_capture_${System.currentTimeMillis()}_",
                    ".jpg",
                    cacheDir
                )
                val photoUri = FileProvider.getUriForFile(
                    this,
                    "$packageName.fileprovider",
                    photoFile
                )
                cameraPhotoUri = photoUri
                cameraPhotoFile = photoFile
                Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).apply {
                    putExtra(android.provider.MediaStore.EXTRA_OUTPUT, photoUri)
                    addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } catch (_: Exception) {
                cameraPhotoUri = null
                cameraPhotoFile = null
                null
            }

            val contentIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                val mimeTypes = fileChooserParams?.acceptTypes
                    ?.filter { it.isNotBlank() && it.contains("/") }
                    ?.toTypedArray()
                if (!mimeTypes.isNullOrEmpty()) {
                    putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes)
                }
            }

            val chooserIntent = Intent(Intent.ACTION_CHOOSER).apply {
                putExtra(Intent.EXTRA_INTENT, contentIntent)
                putExtra(Intent.EXTRA_TITLE, "Upload File or Photo to Antigravity")
                if (captureIntent != null) {
                    putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(captureIntent))
                }
            }
            fileChooserLauncher.launch(chooserIntent)
            true
        } catch (_: Exception) {
            fileUploadCallback?.onReceiveValue(null)
            fileUploadCallback = null
            cameraPhotoUri = null
            cameraPhotoFile?.let { runCatching { it.delete() } }
            cameraPhotoFile = null
            Toast.makeText(this, "Unable to open file picker", Toast.LENGTH_SHORT).show()
            false
        }
    }

    private fun handleFileChooserResult(result: ActivityResult) {
        val callback = fileUploadCallback ?: return
        fileUploadCallback = null
        val capturedUri = cameraPhotoUri
        val capturedFile = cameraPhotoFile
        cameraPhotoUri = null
        cameraPhotoFile = null
        if (result.resultCode != Activity.RESULT_OK) {
            if (capturedFile != null && capturedFile.length() == 0L) {
                runCatching { capturedFile.delete() }
            }
            callback.onReceiveValue(null)
            return
        }
        val uris = mutableListOf<Uri>()
        val data = result.data
        if (data != null) {
            val clip = data.clipData
            if (clip != null) {
                for (i in 0 until clip.itemCount) {
                    clip.getItemAt(i)?.uri?.let { uris.add(it) }
                }
            } else {
                data.data?.let { uris.add(it) }
            }
        }
        if (uris.isEmpty()) {
            if (capturedUri != null && capturedFile != null && capturedFile.exists() && capturedFile.length() > 0L) {
                uris.add(capturedUri)
            } else if (capturedFile != null && capturedFile.length() == 0L) {
                runCatching { capturedFile.delete() }
            }
        } else if (capturedFile != null && capturedFile.length() == 0L) {
            runCatching { capturedFile.delete() }
        }
        if (uris.isEmpty()) {
            callback.onReceiveValue(null)
            return
        }
        val rawArray = uris.toTypedArray()
        if (!AppPreferences(this).isImageCompressionEnabled()) {
            callback.onReceiveValue(rawArray)
            return
        }
        val appCtx = applicationContext
        Thread {
            val optimized = runCatching {
                ImageUploadOptimizer.optimizeUrisIfNeeded(appCtx, rawArray, true)
            }.getOrDefault(rawArray)
            mainHandler.post {
                callback.onReceiveValue(optimized)
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    private fun getCurrentAppVersionCode(): Long {
        return try {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }
        } catch (_: Exception) {
            -1L
        }
    }

    private fun performStartupCacheMaintenance(prefs: AppPreferences): Boolean {
        val currentVersionCode = getCurrentAppVersionCode()
        val lastVersionCode = prefs.getLastSeenVersionCode()
        runCatching { CacheMaintenance.pruneTempFiles(cacheDir) }
        val shouldClean = CacheMaintenance.shouldAutoCleanOnStartup(
            lastVersionCode = lastVersionCode,
            currentVersionCode = currentVersionCode
        )
        var freed = 0L
        if (shouldClean) {
            freed += runCatching { CacheMaintenance.clearDirectoryContents(cacheDir) }.getOrDefault(0L)
            freed += runCatching { CacheMaintenance.clearDirectoryContents(codeCacheDir) }.getOrDefault(0L)
            freed += runCatching { CacheMaintenance.clearDirectoryContents(externalCacheDir) }.getOrDefault(0L)
        }
        if (currentVersionCode > 0L && lastVersionCode != currentVersionCode) {
            prefs.setLastSeenVersionCode(currentVersionCode)
        }
        startupDiagState.value = "upgraded:$shouldClean($lastVersionCode->$currentVersionCode), freed:${CacheMaintenance.formatCacheSize(freed)}"
        return shouldClean
    }

    private fun updateKeepScreenOnFlag(keepOn: Boolean) {
        if (keepOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun updatePrivacyScreenFlag(secure: Boolean) {
        if (secure) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    companion object {
        fun prewarmUrl(url: String?) {
            if (url.isNullOrBlank()) return
            Thread {
                try {
                    val conn = URL(url).openConnection() as? HttpURLConnection ?: return@Thread
                    conn.requestMethod = "HEAD"
                    conn.connectTimeout = 2500
                    conn.readTimeout = 2500
                    conn.instanceFollowRedirects = false
                    conn.connect()
                    conn.disconnect()
                } catch (_: Exception) {
                }
            }.apply {
                isDaemon = true
                start()
            }
        }
    }
}

@Composable
fun AntigravityRemoteScreen(
    isDarkTheme: Boolean,
    deepLinkUrl: String?,
    onConsumeDeepLinkUrl: () -> Unit,
    pendingChatNav: PendingChatNavigation?,
    onConsumePendingChatNav: () -> Unit,
    sharedPrompt: String?,
    onConsumeSharedPrompt: () -> Unit,
    usageRefreshTick: Int,
    webViewGeneration: Int,
    onBumpWebViewGeneration: () -> Unit,
    keepAliveSynced: Boolean,
    onKeepAliveChanged: (Boolean) -> Unit,
    onWebViewCreated: (WebView, List<ScriptHandler>) -> Unit,
    onWebViewDestroyed: (WebView) -> Unit,
    onShowFileChooser: (ValueCallback<Array<Uri>>, WebChromeClient.FileChooserParams?) -> Boolean,
    onWebPermissionRequest: (PermissionRequest) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onTogglePrivacySecure: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onAgentEvent: (String, String) -> Unit,
    onActiveUrlChanged: (String) -> Unit,
    onPageNavigationStarted: () -> Unit,
    onHostPickerPageLoaded: (WebView) -> Unit,
    onUserRequestedHostPicker: () -> Unit,
    onDisconnectCardStateChanged: (Boolean) -> Unit,
    onRemoteReadyConfirmed: () -> Unit,
    onRemoteSessionStuck: (String) -> Unit,
    onRemoteSessionHealthy: () -> Unit,
    onForceReconnect: () -> Unit,
    onRestartAppProcess: () -> Unit,
    onSwitchInstance: () -> Unit,
    onDismissMask: () -> Unit,
    @Suppress("UNUSED_PARAMETER") savedRemoteUrl: String?,
    @Suppress("UNUSED_PARAMETER") userRequestedHostPicker: Boolean,
    remoteSessionReady: Boolean,
    @Suppress("UNUSED_PARAMETER") remoteDisconnectCardVisible: Boolean,
    @Suppress("UNUSED_PARAMETER") portalConfirmedAuthPage: Boolean,
    @Suppress("UNUSED_PARAMETER") userDismissedMask: Boolean,
    hasNetworkOnline: Boolean,
    autoReloadDiag: String,
    startupDiag: String,
    hostPickerDiag: String
) {
    val context = LocalContext.current
    val view = LocalView.current
    val cs = MaterialTheme.colorScheme
    val prefs = remember { AppPreferences(context) }

    val initialUrl = remember {
        AntigravityConfig.resolveInitialLaunchUrl(deepLinkUrl, prefs.getLastVisitedUrl())
    }

    var currentUrl by remember { mutableStateOf(initialUrl) }
    var pageTitle by remember { mutableStateOf("Antigravity") }
    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var connectionError by remember { mutableStateOf<String?>(null) }

    var keepScreenOn by remember { mutableStateOf(prefs.isKeepScreenOn()) }
    var keepAliveEnabled by remember { mutableStateOf(keepAliveSynced) }
    LaunchedEffect(keepAliveSynced) {
        keepAliveEnabled = keepAliveSynced
    }
    var desktopMode by remember { mutableStateOf(prefs.isDesktopViewportMode()) }
    var cleanWebRtcMode by remember { mutableStateOf(prefs.isCleanWebRtcMode()) }
    var chineseUiEnabled by remember { mutableStateOf(prefs.isChineseUiEnabled()) }
    var imageCompressionEnabled by remember { mutableStateOf(prefs.isImageCompressionEnabled()) }
    var biometricLockEnabled by remember { mutableStateOf(prefs.isBiometricLockEnabled()) }
    var backgroundAlertsEnabled by remember { mutableStateOf(prefs.isBackgroundAlertsEnabled()) }
    var dangerHighlightEnabled by remember { mutableStateOf(prefs.isDangerHighlightEnabled()) }
    var privacySecureEnabled by remember { mutableStateOf(prefs.isPrivacyScreenSecureEnabled()) }
    var customPhrases by remember { mutableStateOf(prefs.getCustomQuickPhrases()) }
    var accountAliases by remember { mutableStateOf(prefs.getAccountAliases()) }
    var lockedAccountIndexState by remember { mutableIntStateOf(prefs.getLockedAccountIndex() ?: 0) }
    var showAccountSwitcherDialog by remember { mutableStateOf(false) }
    var showPhraseManagerDialog by remember { mutableStateOf(false) }
    var pendingAccountSwitch by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val mainLooperHandler = remember { Handler(Looper.getMainLooper()) }
    val installedVersion = remember { AppUpdater.getInstalledVersion(context) }
    var autoCheckUpdatesEnabled by remember { mutableStateOf(prefs.isAutoCheckUpdatesEnabled()) }
    var availableUpdateRelease by remember { mutableStateOf<UpdateReleaseInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateStatusText by remember { mutableStateOf<String?>(null) }
    var updateErrorText by remember { mutableStateOf<String?>(null) }
    var isDownloadingApk by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf(0L to 0L) }
    var downloadedApkFile by remember { mutableStateOf<File?>(null) }
    var awaitingInstallPermission by remember { mutableStateOf(false) }

    val triggerManualUpdateCheck: (Boolean) -> Unit = { openDialogImmediately ->
        if (!isCheckingUpdate) {
            isCheckingUpdate = true
            updateErrorText = null
            if (openDialogImmediately) {
                updateStatusText = "正在从 GitHub Release 获取最新版本信息..."
                showUpdateDialog = true
            }
            coroutineScope.launch {
                val res = withContext(Dispatchers.IO) {
                    AppUpdater.checkForUpdate(installedVersion)
                }
                prefs.setLastUpdateCheckAtMs(System.currentTimeMillis())
                isCheckingUpdate = false
                when (res) {
                    is UpdateCheckResult.UpdateAvailable -> {
                        availableUpdateRelease = res.release
                        updateStatusText = "发现可用新版本 v${res.release.versionName}"
                        val skipped = prefs.getSkippedUpdateVersionCode()
                        if (openDialogImmediately || (res.release.versionCode > 0L && res.release.versionCode != skipped)) {
                            showUpdateDialog = true
                        }
                    }
                    is UpdateCheckResult.UpToDate -> {
                        availableUpdateRelease = null
                        updateStatusText = "当前已是最新版本（v${installedVersion.versionName}）"
                    }
                    is UpdateCheckResult.Error -> {
                        updateErrorText = res.message
                        updateStatusText = null
                    }
                }
            }
        } else if (openDialogImmediately) {
            showUpdateDialog = true
        }
    }

    LaunchedEffect(Unit) {
        if (prefs.isAutoCheckUpdatesEnabled()) {
            val elapsed = System.currentTimeMillis() - prefs.getLastUpdateCheckAtMs()
            if (elapsed >= AppUpdater.AUTO_CHECK_INTERVAL_MS || prefs.getLastUpdateCheckAtMs() == 0L) {
                delay(2_200L)
                triggerManualUpdateCheck(false)
            }
        }
    }
    var showQuickBar by remember { mutableStateOf(prefs.isQuickBarVisible()) }
    var immersiveMode by remember { mutableStateOf(prefs.isImmersiveMode()) }
    var webToolbarMounted by remember { mutableStateOf(false) }

    var showUsageHud by remember { mutableStateOf(prefs.isUsageHudVisible()) }
    var autoCompactEnabled by remember { mutableStateOf(prefs.isAutoCompactEnabled()) }
    var autoCompactThreshold by remember { mutableStateOf(prefs.getAutoCompactThresholdTokens()) }
    var autoCompactLedger by remember { mutableStateOf(prefs.getAutoCompactLedger()) }
    var lastAutoCompactStatus by remember { mutableStateOf("idle") }
    var autoCompactRelaySeq by remember { mutableIntStateOf(0) }
    var autoCompactRelaySignal by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var liveContextConvIds by remember { mutableStateOf(emptySet<String>()) }
    var showUsageSheet by remember { mutableStateOf(false) }
    var usageState by remember {
        mutableStateOf(UsageStatsParser.fromCacheJson(prefs.getCachedUsageJson()))
    }

    var showOverflowMenu by remember { mutableStateOf(false) }
    var showCustomPromptDialog by remember { mutableStateOf(false) }
    var customPromptText by remember { mutableStateOf("") }

    var webViewInstance by remember { mutableStateOf<WebView?>(null) }

    val applyFullscreen: (Boolean) -> Unit = remember(prefs) {
        { enabled: Boolean ->
            immersiveMode = enabled
            prefs.setImmersiveMode(enabled)
            if (!enabled) {
                webToolbarMounted = false
            }
            webViewInstance?.let { wv ->
                wv.postDelayed({
                    if (webViewInstance === wv) {
                        wv.requestLayout()
                        wv.evaluateJavascript("window.dispatchEvent(new Event('resize'));", null)
                    }
                }, 250L)
            }
        }
    }

    LaunchedEffect(keepScreenOn) {
        onToggleKeepScreenOn(keepScreenOn)
    }

    LaunchedEffect(privacySecureEnabled) {
        onTogglePrivacySecure(privacySecureEnabled)
    }

    LaunchedEffect(currentUrl) {
        onActiveUrlChanged(currentUrl)
    }

    LaunchedEffect(deepLinkUrl, webViewInstance) {
        val pendingUrl = deepLinkUrl
        val wv = webViewInstance
        if (!pendingUrl.isNullOrBlank() && wv != null) {
            onConsumeDeepLinkUrl()
            if (pendingUrl != currentUrl) {
                wv.loadUrl(pendingUrl)
            }
        }
    }

    LaunchedEffect(immersiveMode, webViewInstance) {
        webViewInstance?.evaluateJavascript(
            AntigravityConfig.buildSyncFullscreenScript(immersiveMode),
            null
        )
    }

    LaunchedEffect(
        usageState.activeConversationId,
        usageState.conversations,
        usageState.quotaBuckets,
        usageState.lastQuotaUpdatedAtMs,
        usageState.lastTokenUpdatedAtMs
    ) {
        delay(1200L)
        val snapshot = usageState
        val encoded = withContext(Dispatchers.Default) {
            UsageStatsParser.toCacheJson(snapshot)
        }
        prefs.setCachedUsageJson(encoded)
    }

    val latestUsageState by rememberUpdatedState(usageState)
    val latestAutoCompactLedger by rememberUpdatedState(autoCompactLedger)
    val latestLiveContextConvIds by rememberUpdatedState(liveContextConvIds)
    val latestOnRemoteSessionStuck by rememberUpdatedState(onRemoteSessionStuck)
    val latestOnRemoteSessionHealthy by rememberUpdatedState(onRemoteSessionHealthy)
    val latestOnUserRequestedHostPicker by rememberUpdatedState(onUserRequestedHostPicker)
    val latestOnDisconnectCardStateChanged by rememberUpdatedState(onDisconnectCardStateChanged)
    val latestOnRemoteReadyConfirmed by rememberUpdatedState(onRemoteReadyConfirmed)
    val latestOnPageNavigationStarted by rememberUpdatedState(onPageNavigationStarted)
    val latestOnAgentEvent by rememberUpdatedState(onAgentEvent)
    var docStartDiag by remember { mutableStateOf("unregistered") }
    val zhCnDiagByFrame = remember { LinkedHashMap<String, String>() }
    var latestZhCnDiag by remember { mutableStateOf("unreported") }
    val latestTopUrlRef = remember { AtomicReference(initialUrl) }
    val pendingPromptDispatches = remember { LinkedHashMap<String, PendingPromptDispatch>() }
    val showReconnectingMask = false
    val latestDownloadedApkFile by rememberUpdatedState(downloadedApkFile)
    val latestAwaitingInstallPermission by rememberUpdatedState(awaitingInstallPermission)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, prefs) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                prefs.setCachedUsageJson(UsageStatsParser.toCacheJson(latestUsageState))
                prefs.setAutoCompactLedger(latestAutoCompactLedger)
            } else if (event == Lifecycle.Event.ON_RESUME) {
                val apk = latestDownloadedApkFile
                if (latestAwaitingInstallPermission && apk != null && apk.exists() && AppUpdater.canInstallPackages(context)) {
                    awaitingInstallPermission = false
                    runCatching {
                        context.startActivity(AppUpdater.buildInstallApkIntent(context, apk))
                    }.onFailure { err ->
                        Toast.makeText(context, "调起系统安装器失败：${err.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    val markConvCompactedAndPersist: (String, Long, Int, Long) -> Unit = { rawCid, sentAt, genCount, ctxTokens ->
        val normCid = UsageStatsParser.normalizeConversationId(rawCid)
        if (normCid.isNotBlank() && normCid != "__active__") {
            val updatedLedger = AutoCompactPolicy.recordCompacted(
                ledger = latestAutoCompactLedger,
                conversationId = normCid,
                nowMs = sentAt,
                generationCount = genCount,
                contextTokens = ctxTokens
            )
            if (updatedLedger != latestAutoCompactLedger) {
                autoCompactLedger = updatedLedger
                prefs.setAutoCompactLedger(updatedLedger)
            }
        }
    }
    val autoCompactTriggerKey = usageState.activeConversation?.let {
        Triple(it.conversationId, it.estimatedContextTokens, it.generationCount)
    }
    LaunchedEffect(
        autoCompactTriggerKey,
        autoCompactLedger,
        liveContextConvIds,
        autoCompactEnabled,
        autoCompactThreshold,
        webViewInstance
    ) {
        val active = usageState.activeConversation
        val wv = webViewInstance ?: return@LaunchedEffect
        if (!AutoCompactPolicy.shouldTrigger(
                enabled = autoCompactEnabled,
                active = active,
                thresholdTokens = autoCompactThreshold,
                ledger = autoCompactLedger,
                hasLiveContext = active != null && active.conversationId in liveContextConvIds
            )
        ) {
            return@LaunchedEffect
        }
        // Wait until generation settles idle (up to 24 checks x 3.5s) before injecting /compact
        val cid = active!!.conversationId
        var attempt = 0
        while (attempt < 24) {
            delay(3500L)
            attempt++
            val currentActive = latestUsageState.activeConversation
            if (currentActive == null ||
                currentActive.conversationId != cid ||
                !AutoCompactPolicy.shouldTrigger(
                    enabled = autoCompactEnabled,
                    active = currentActive,
                    thresholdTokens = autoCompactThreshold,
                    ledger = latestAutoCompactLedger,
                    hasLiveContext = currentActive.conversationId in latestLiveContextConvIds
                )
            ) {
                lastAutoCompactStatus = "ABORTED_POST_SETTLE"
                break
            }
            val currentGenCount = currentActive.generationCount
            val currentCtxTokens = currentActive.estimatedContextTokens
            val beforeRelaySeq = autoCompactRelaySignal?.first ?: 0
            var evalResult: String? = null
            var done = false
            wv.evaluateJavascript(AntigravityConfig.buildAutoCompactIfIdleScript()) { res ->
                evalResult = res
                done = true
            }
            var waited = 0
            while (!done && waited < 2000) {
                delay(100L)
                waited += 100
            }
            var cleanRes = (evalResult ?: "NULL").trim('"')
            if (cleanRes.startsWith("RELAYED_TO_FRAMES") || cleanRes.startsWith("VERIFYING_")) {
                var relayWait = 0
                var gotRelay = false
                while (relayWait < 3500) {
                    val sig = autoCompactRelaySignal
                    if (sig != null && sig.first > beforeRelaySeq) {
                        cleanRes = sig.second
                        gotRelay = true
                        break
                    }
                    delay(100L)
                    relayWait += 100
                }
                if (!gotRelay) {
                    cleanRes = "RELAY_TIMEOUT"
                }
            }
            lastAutoCompactStatus = cleanRes
            if (cleanRes == "AUTO_COMPACT_SENT") {
                val sentAt = System.currentTimeMillis()
                markConvCompactedAndPersist(cid, sentAt, currentGenCount, currentCtxTokens)
                Toast.makeText(
                    context,
                    "Auto-compacting chat (Ctx >= ${UsageStatsFormatter.formatTokensCompact(autoCompactThreshold)})",
                    Toast.LENGTH_SHORT
                ).show()
                break
            }
            if (cleanRes == "ALREADY_COMPACTED_DOM") {
                markConvCompactedAndPersist(cid, System.currentTimeMillis(), currentGenCount, currentCtxTokens)
                break
            }
            if (cleanRes != "BUSY") {
                break
            }
        }
    }

    val pillSegments = remember(
        usageState.activeConversationId,
        usageState.activeConversation,
        usageState.quotaBuckets
    ) {
        UsageStatsFormatter.buildCompactPillSegments(usageState, System.currentTimeMillis())
    }
    val pillLabelAndSev = remember(pillSegments) {
        UsageStatsFormatter.buildCompactPillLabelFromSegments(pillSegments)
    }
    val pillSegmentsJson = remember(pillSegments) {
        UsageStatsFormatter.compactPillSegmentsToJson(pillSegments)
    }
    val inlinePillEnabled = showUsageHud && immersiveMode
    LaunchedEffect(inlinePillEnabled, pillLabelAndSev, pillSegmentsJson, webViewInstance) {
        webViewInstance?.evaluateJavascript(
            AntigravityConfig.buildUpdateInlineUsagePillScript(
                enabled = inlinePillEnabled,
                label = pillLabelAndSev.first,
                severity = pillLabelAndSev.second,
                segmentsJson = pillSegmentsJson
            ),
            null
        )
    }

    LaunchedEffect(usageRefreshTick, webViewInstance) {
        if (usageRefreshTick > 0) {
            delay(2500L)
            webViewInstance?.evaluateJavascript(
                AntigravityConfig.buildRefreshQuotaScript(force = false),
                null
            )
        }
    }

    LaunchedEffect(showUsageSheet, webViewInstance) {
        if (showUsageSheet) {
            val wv = webViewInstance
            if (wv != null) {
                if (usageState.quotaBuckets.none { it.source == "summary" && !it.disabled }) {
                    wv.evaluateJavascript(AntigravityConfig.buildRefreshQuotaScript(force = false), null)
                }
                if ((usageState.activeConversation?.generationCount ?: 0) == 0) {
                    wv.evaluateJavascript(AntigravityConfig.buildRefreshConversationUsageScript(force = false), null)
                }
            }
        }
    }

    LaunchedEffect(isDarkTheme, webViewInstance) {
        val bg = AndroidColor.parseColor(if (isDarkTheme) "#0B0F19" else "#F8FAFC")
        webViewInstance?.setBackgroundColor(bg)
    }

    LaunchedEffect(pendingChatNav, webViewInstance, isLoading) {
        val nav = pendingChatNav
        val wv = webViewInstance
        if (nav != null && wv != null && !isLoading) {
            wv.evaluateJavascript(
                AntigravityConfig.buildOpenConversationScript(nav.conversationId, nav.hostName),
                null
            )
            onConsumePendingChatNav()
        }
    }

    fun completePromptDispatch(cmdId: String, status: String) {
        val pending = pendingPromptDispatches.remove(cmdId) ?: return
        if (status == "INJECTED_OK") {
            val conv = pending.markCompactConv
            if (conv != null && conv.conversationId.isNotBlank()) {
                markConvCompactedAndPersist(
                    conv.conversationId,
                    System.currentTimeMillis(),
                    conv.generationCount,
                    conv.estimatedContextTokens
                )
            }
            if (pending.successMsg.isNotBlank()) {
                Toast.makeText(context, pending.successMsg, Toast.LENGTH_SHORT).show()
            }
        } else {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(pending.clipTitle, pending.prompt))
            Toast.makeText(context, pending.fallbackMsg, Toast.LENGTH_SHORT).show()
        }
    }

    fun dispatchPromptToWebView(
        prompt: String,
        autoSubmit: Boolean,
        clipTitle: String,
        successMsg: String,
        fallbackMsg: String,
        delayMs: Long = 0L,
        markCompactConv: ConversationUsageSnapshot? = null
    ) {
        val wv = webViewInstance
        if (wv == null) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(clipTitle, prompt))
            Toast.makeText(context, fallbackMsg, Toast.LENGTH_SHORT).show()
            return
        }
        val runDispatch = {
            if (webViewInstance === wv) {
                wv.requestFocus()
                val cmdId = "pr_${System.currentTimeMillis()}_${(1000..9999).random()}"
                val script = AntigravityConfig.buildPromptInjectionScript(
                    textToInsert = prompt,
                    autoSend = autoSubmit,
                    commandId = cmdId
                )
                pendingPromptDispatches[cmdId] = PendingPromptDispatch(
                    prompt = prompt,
                    clipTitle = clipTitle,
                    successMsg = successMsg,
                    fallbackMsg = fallbackMsg,
                    markCompactConv = markCompactConv
                )
                wv.evaluateJavascript(script) { result ->
                    val clean = result?.trim()?.trim('"') ?: ""
                    when {
                        clean == "INJECTED_OK" || clean.contains("INJECTED_OK") -> {
                            completePromptDispatch(cmdId, "INJECTED_OK")
                        }
                        clean.startsWith("RELAYED:") -> {
                            wv.postDelayed({
                                if (pendingPromptDispatches.containsKey(cmdId)) {
                                    completePromptDispatch(cmdId, "TIMEOUT")
                                }
                            }, 1_400L)
                        }
                        else -> {
                            completePromptDispatch(cmdId, clean.ifBlank { "NO_COMPOSER_FOUND" })
                        }
                    }
                }
            }
        }
        if (delayMs > 0L) {
            wv.postDelayed(runDispatch, delayMs)
        } else {
            runDispatch()
        }
    }

    LaunchedEffect(sharedPrompt, webViewInstance, isLoading) {
        val prompt = sharedPrompt
        val wv = webViewInstance
        if (!prompt.isNullOrBlank() && wv != null && !isLoading) {
            dispatchPromptToWebView(
                prompt = prompt,
                autoSubmit = false,
                clipTitle = "Shared Prompt",
                successMsg = "已将分享文本填入输入框",
                fallbackMsg = "已复制分享文本，请在输入框粘贴"
            )
            onConsumeSharedPrompt()
        }
    }

    val compactTitleStyle = remember {
        TextStyle(fontSize = 13.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold)
    }
    val compactSubStyle = remember {
        TextStyle(fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Normal)
    }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cs.background)
            ) {
                AnimatedVisibility(
                    visible = !immersiveMode,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(cs.background)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    webViewInstance?.goBack()
                                },
                                enabled = canGoBack,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = if (canGoBack) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.35f),
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp),
                                shape = RoundedCornerShape(21.dp),
                                color = cs.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (connectionError != null) AgyDanger else cs.outline
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val statusColor = when {
                                        connectionError != null -> AgyDanger
                                        isLoading || showReconnectingMask -> AgyAmberWarn
                                        else -> AgyEmeraldOnline
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(statusColor, CircleShape)
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Antigravity",
                                                style = compactTitleStyle,
                                                color = cs.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = cs.primary.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = "OFFICIAL",
                                                    fontSize = 9.sp,
                                                    lineHeight = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = cs.primary,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(1.dp))
                                        Text(
                                            text = currentUrl.removePrefix("https://").removePrefix("http://"),
                                            style = compactSubStyle,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(2.dp))

                            IconButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    val next = !showQuickBar
                                    showQuickBar = next
                                    prefs.setQuickBarVisible(next)
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Terminal,
                                    contentDescription = "Toggle Slash Commands Bar",
                                    tint = if (showQuickBar) cs.primary else cs.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    connectionError = null
                                    webViewInstance?.reload()
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Reload",
                                    tint = cs.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    applyFullscreen(!immersiveMode)
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = if (immersiveMode) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                    contentDescription = "Toggle Fullscreen",
                                    tint = if (immersiveMode) cs.primary else cs.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            Box {
                                IconButton(
                                    onClick = { showOverflowMenu = true },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MoreVert,
                                        contentDescription = "More Options",
                                        tint = cs.onSurface,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }

                                DropdownMenu(
                                    expanded = showOverflowMenu,
                                    onDismissRequest = { showOverflowMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Antigravity 首页") },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Home, contentDescription = null)
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            connectionError = null
                                            onUserRequestedHostPicker()
                                            webViewInstance?.loadUrl(AntigravityConfig.OFFICIAL_PORTAL_URL)
                                        }
                                    )

                                    if (canGoForward) {
                                        DropdownMenuItem(
                                            text = { Text("前进") },
                                            leadingIcon = {
                                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                webViewInstance?.goForward()
                                            }
                                        )
                                    }

                                    DropdownMenuItem(
                                        text = { Text("强制重连") },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Sync, contentDescription = null, tint = cs.primary)
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            connectionError = null
                                            onForceReconnect()
                                            Toast.makeText(context, "正在重连会话…", Toast.LENGTH_SHORT).show()
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = { Text("重置 WebView") },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = AgyAmberWarn)
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            connectionError = null
                                            Toast.makeText(context, "正在重置 WebView…", Toast.LENGTH_SHORT).show()
                                            onRestartAppProcess()
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (cleanWebRtcMode) {
                                                    "纯净 WebRTC 模式：开"
                                                } else {
                                                    "纯净 WebRTC 模式：关"
                                                }
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.Sync,
                                                contentDescription = null,
                                                tint = if (cleanWebRtcMode) AgyEmeraldOnline else cs.onSurfaceVariant
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            val next = !cleanWebRtcMode
                                            cleanWebRtcMode = next
                                            prefs.setCleanWebRtcMode(next)
                                            Toast.makeText(
                                                context,
                                                if (next) "已开启纯净 WebRTC 模式，正在重置 WebView…" else "已关闭纯净 WebRTC 模式，正在重置 WebView…",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            onRestartAppProcess()
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = { Text("清理缓存并重载") },
                                        leadingIcon = {
                                            Icon(Icons.Filled.CleaningServices, contentDescription = null)
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            connectionError = null
                                            webViewInstance?.let { wv ->
                                                wv.settings.cacheMode = WebSettings.LOAD_NO_CACHE
                                                wv.clearCache(true)
                                                wv.evaluateJavascript(
                                                    "(function(){try{if(window.caches&&caches.keys){caches.keys().then(function(ks){ks.forEach(function(k){caches.delete(k);});});}if(navigator.serviceWorker&&navigator.serviceWorker.getRegistrations){navigator.serviceWorker.getRegistrations().then(function(rs){rs.forEach(function(r){r.unregister();});});}}catch(_){}})();",
                                                    null
                                                )
                                                Thread {
                                                    val freed =
                                                        CacheMaintenance.clearNonWebViewCacheContents(context.cacheDir) +
                                                            CacheMaintenance.clearDirectoryContents(context.codeCacheDir)
                                                    wv.postDelayed({
                                                        if (webViewInstance === wv) {
                                                            wv.reload()
                                                            Toast.makeText(
                                                                context,
                                                                if (freed > 0L) {
                                                                    "已清理缓存（${CacheMaintenance.formatCacheSize(freed)}）并重载"
                                                                } else {
                                                                    "已清理 WebView 缓存并重载"
                                                                },
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                    }, 200L)
                                                }.apply {
                                                    isDaemon = true
                                                    start()
                                                }
                                            }
                                        }
                                    )

                                    HorizontalDivider()

                                    DropdownMenuItem(
                                        text = {
                                            Text(if (immersiveMode) "退出全屏模式" else "沉浸式全屏模式")
                                        },
                                        leadingIcon = {
                                            Icon(
                                                if (immersiveMode) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                                contentDescription = null,
                                                tint = cs.primary
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            applyFullscreen(!immersiveMode)
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = { Text("用量与配额详情") },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.DataUsage,
                                                contentDescription = null,
                                                tint = cs.primary
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            showUsageSheet = true
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text(if (showUsageHud) "顶部用量条：开" else "顶部用量条：关")
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.DataUsage,
                                                contentDescription = null,
                                                tint = if (showUsageHud) AgyEmeraldOnline else cs.onSurfaceVariant
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            val next = !showUsageHud
                                            showUsageHud = next
                                            prefs.setUsageHudVisible(next)
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text(if (desktopMode) "切换为手机版视图" else "切换为桌面版视图")
                                        },
                                        leadingIcon = {
                                            Icon(
                                                if (desktopMode) Icons.Filled.PhoneAndroid else Icons.Filled.DesktopWindows,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            val next = !desktopMode
                                            desktopMode = next
                                            prefs.setDesktopViewportMode(next)
                                            webViewInstance?.let { wv ->
                                                wv.settings.userAgentString = if (next) {
                                                    AntigravityConfig.DESKTOP_CHROME_USER_AGENT
                                                } else {
                                                    AntigravityConfig.buildSanitizedUserAgent(
                                                        WebSettings.getDefaultUserAgent(context)
                                                    )
                                                }
                                                wv.settings.useWideViewPort = true
                                                wv.settings.loadWithOverviewMode = next
                                                wv.reload()
                                            }
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text(if (keepScreenOn) "屏幕常亮：开" else "屏幕常亮：关")
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.LightMode,
                                                contentDescription = null,
                                                tint = if (keepScreenOn) AgyAmberWarn else cs.onSurfaceVariant
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            val next = !keepScreenOn
                                            keepScreenOn = next
                                            prefs.setKeepScreenOn(next)
                                            Toast.makeText(
                                                context,
                                                if (next) "已开启屏幕常亮" else "已恢复系统自动息屏",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text(if (keepAliveEnabled) "后台保活：开" else "后台保活：关")
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.Sync,
                                                contentDescription = null,
                                                tint = if (keepAliveEnabled) AgyEmeraldOnline else cs.onSurfaceVariant
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            val next = !keepAliveEnabled
                                            keepAliveEnabled = next
                                            prefs.setKeepAliveEnabled(next)
                                            onKeepAliveChanged(next)
                                            if (next) {
                                                ConnectionKeepAliveService.start(context)
                                            } else {
                                                ConnectionKeepAliveService.stop(context)
                                            }
                                            webViewInstance?.setRendererPriorityPolicy(
                                                WebView.RENDERER_PRIORITY_IMPORTANT,
                                                !next
                                            )
                                            Toast.makeText(
                                                context,
                                                if (next) "已开启后台连接保活" else "已暂停后台保活",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text(if (chineseUiEnabled) "界面汉化：开" else "界面汉化：关（英文原版）")
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.Translate,
                                                contentDescription = null,
                                                tint = if (chineseUiEnabled) AgyEmeraldOnline else cs.onSurfaceVariant
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            val next = !chineseUiEnabled
                                            chineseUiEnabled = next
                                            prefs.setChineseUiEnabled(next)
                                            webViewInstance?.let { wv ->
                                                val script = if (next) {
                                                    "if (window.__agyZhCnInstalled) { ${ChineseLocalizationLoader.buildToggleScript(true)} } else { ${ChineseLocalizationLoader.buildInjectionScript(context, true)} }"
                                                } else {
                                                    ChineseLocalizationLoader.buildToggleScript(false)
                                                }
                                                if (script.isNotBlank()) {
                                                    wv.evaluateJavascript(script, null)
                                                }
                                            }
                                            Toast.makeText(
                                                context,
                                                if (next) "已开启中文界面汉化" else "已切换回英文原版界面",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text("管理快捷常用语")
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.KeyboardCommandKey,
                                                contentDescription = null,
                                                tint = cs.primary
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            showPhraseManagerDialog = true
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text(if (imageCompressionEnabled) "传图自动压缩：开" else "传图自动压缩：关")
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.PhotoSizeSelectLarge,
                                                contentDescription = null,
                                                tint = if (imageCompressionEnabled) AgyEmeraldOnline else cs.onSurfaceVariant
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            val next = !imageCompressionEnabled
                                            imageCompressionEnabled = next
                                            prefs.setImageCompressionEnabled(next)
                                            Toast.makeText(
                                                context,
                                                if (next) "大图上传前将自动压缩（省流量提速）" else "已关闭图片压缩（原图上传）",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text(if (backgroundAlertsEnabled) "后台审批/完成提醒：开" else "后台审批/完成提醒：关")
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.Notifications,
                                                contentDescription = null,
                                                tint = if (backgroundAlertsEnabled) AgyEmeraldOnline else cs.onSurfaceVariant
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            val next = !backgroundAlertsEnabled
                                            backgroundAlertsEnabled = next
                                            prefs.setBackgroundAlertsEnabled(next)
                                            if (next) {
                                                onRequestNotificationPermission()
                                            }
                                            webViewInstance?.evaluateJavascript(
                                                SessionObserverLoader.buildConfigUpdateScript(next, dangerHighlightEnabled),
                                                null
                                            )
                                            Toast.makeText(
                                                context,
                                                if (next) "切到后台遇到审批或完成时将通知震动提醒" else "已关闭后台审批与完成提醒",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text(if (dangerHighlightEnabled) "高危按钮警示框：开" else "高危按钮警示框：关")
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.Warning,
                                                contentDescription = null,
                                                tint = if (dangerHighlightEnabled) AgyAmberWarn else cs.onSurfaceVariant
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            val next = !dangerHighlightEnabled
                                            dangerHighlightEnabled = next
                                            prefs.setDangerHighlightEnabled(next)
                                            webViewInstance?.evaluateJavascript(
                                                SessionObserverLoader.buildConfigUpdateScript(backgroundAlertsEnabled, next),
                                                null
                                            )
                                            Toast.makeText(
                                                context,
                                                if (next) "已开启高危授权按钮警示边框" else "已关闭按钮警示边框",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text(if (privacySecureEnabled) "隐私防截屏/黑屏：开" else "隐私防截屏/黑屏：关")
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.Security,
                                                contentDescription = null,
                                                tint = if (privacySecureEnabled) AgyEmeraldOnline else cs.onSurfaceVariant
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            val next = !privacySecureEnabled
                                            privacySecureEnabled = next
                                            prefs.setPrivacyScreenSecureEnabled(next)
                                            Toast.makeText(
                                                context,
                                                if (next) "已开启隐私保护（禁止截屏与后台卡片预览）" else "已关闭隐私防截屏",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text(if (biometricLockEnabled) "指纹 / 生物识别锁：开" else "指纹 / 生物识别锁：关")
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.Lock,
                                                contentDescription = null,
                                                tint = if (biometricLockEnabled) AgyEmeraldOnline else cs.onSurfaceVariant
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            val next = !biometricLockEnabled
                                            if (next && !BiometricLockManager.canAuthenticate(context)) {
                                                Toast.makeText(
                                                    context,
                                                    "设备未开启指纹/面容或锁屏密码，无法启用应用锁",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            } else {
                                                biometricLockEnabled = next
                                                prefs.setBiometricLockEnabled(next)
                                                Toast.makeText(
                                                    context,
                                                    if (next) "已开启应用锁（离开超过 15 秒自动锁定）" else "已关闭指纹应用锁",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            val alias = accountAliases[lockedAccountIndexState]
                                            val tag = if (alias.isNullOrBlank()) "/u/$lockedAccountIndexState" else "/u/$lockedAccountIndexState · $alias"
                                            Text("切换 Google 账号（$tag）")
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Filled.AccountCircle, contentDescription = null, tint = cs.primary)
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            showAccountSwitcherDialog = true
                                        }
                                    )

                                    HorizontalDivider()

                                    DropdownMenuItem(
                                        text = { Text("允许后台不限制耗电") },
                                        leadingIcon = {
                                            Icon(Icons.Filled.BatteryChargingFull, contentDescription = null)
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            openBatteryOptimizationSettings(context)
                                        }
                                    )

                                    HorizontalDivider()

                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (availableUpdateRelease != null) {
                                                    "检查应用更新（发现 v${availableUpdateRelease!!.versionName}）"
                                                } else {
                                                    "检查应用更新（v${installedVersion.versionName}）"
                                                }
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.SystemUpdate,
                                                contentDescription = null,
                                                tint = if (availableUpdateRelease != null) cs.primary else cs.onSurface
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            triggerManualUpdateCheck(true)
                                        }
                                    )

                                    HorizontalDivider()

                                    DropdownMenuItem(
                                        text = { Text("在系统浏览器中打开") },
                                        leadingIcon = {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            openInBrowser(context, currentUrl)
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = { Text("分享当前链接") },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Share, contentDescription = null)
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, "$pageTitle — $currentUrl")
                                            }
                                            context.startActivity(
                                                Intent.createChooser(shareIntent, "分享 Antigravity 链接")
                                            )
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = { Text("复制当前网址") },
                                        leadingIcon = {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = null)
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("Antigravity URL", currentUrl))
                                            Toast.makeText(context, "已复制网址到剪贴板", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            }
                        }

                        if (isLoading && loadProgress in 1..99) {
                            LinearProgressIndicator(
                                progress = { loadProgress / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp),
                                color = cs.primary,
                                trackColor = cs.surfaceVariant
                            )
                        } else {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = cs.outline.copy(alpha = 0.5f)
                            )
                        }

                        AnimatedVisibility(
                            visible = showUsageHud,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            UsageHudStrip(
                                state = usageState,
                                onOpenDetails = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    showUsageSheet = true
                                }
                            )
                        }
                    }
                }

                // Slim fallback fullscreen exit bar when web page's own top toolbar isn't detected
                AnimatedVisibility(
                    visible = immersiveMode && (!webToolbarMounted || showReconnectingMask),
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(cs.background)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val dotColor = when {
                                connectionError != null -> AgyDanger
                                isLoading || showReconnectingMask -> AgyAmberWarn
                                else -> AgyEmeraldOnline
                            }
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(dotColor, CircleShape)
                                )
                                Text(
                                    text = "Antigravity",
                                    style = compactTitleStyle,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (showUsageHud) {
                                Surface(
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            showUsageSheet = true
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = cs.surfaceVariant,
                                    border = BorderStroke(0.5.dp, cs.outline.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        pillSegments.forEachIndexed { idx, seg ->
                                            if (idx > 0) {
                                                Text(
                                                    text = " · ",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = cs.onSurfaceVariant.copy(alpha = 0.65f),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                            val segColor = when (seg.severity) {
                                                "danger" -> AgyDanger
                                                "warn" -> AgyAmberWarn
                                                "ok" -> AgyEmeraldOnline
                                                else -> cs.onSurfaceVariant
                                            }
                                            Text(
                                                text = seg.text,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = FontFamily.Monospace,
                                                color = segColor,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }

                            IconButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    applyFullscreen(false)
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FullscreenExit,
                                    contentDescription = "Exit Fullscreen",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (isLoading && loadProgress in 1..99) {
                            LinearProgressIndicator(
                                progress = { loadProgress / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp),
                                color = cs.primary,
                                trackColor = cs.surfaceVariant
                            )
                        } else {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = cs.outline.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = showQuickBar && !immersiveMode,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = cs.surface,
                    shadowElevation = 4.dp,
                    border = BorderStroke(0.5.dp, cs.outline.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SuggestionChip(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                showCustomPromptDialog = true
                            },
                            label = {
                                Text(
                                    text = "快捷发送",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = cs.primary
                                )
                            },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = cs.surfaceVariant,
                                labelColor = cs.onSurface
                            ),
                            border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.4f))
                        )

                        SuggestionChip(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                applyFullscreen(!immersiveMode)
                            },
                            label = {
                                Text(
                                    text = if (immersiveMode) "退出全屏" else "全屏",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            icon = {
                                Icon(
                                    imageVector = if (immersiveMode) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = cs.primary
                                )
                            },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = cs.surfaceVariant,
                                labelColor = cs.onSurface
                            ),
                            border = BorderStroke(1.dp, cs.outline)
                        )

                        for (phrase in customPhrases) {
                            FilterChip(
                                selected = false,
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    dispatchPromptToWebView(
                                        prompt = phrase.prompt,
                                        autoSubmit = phrase.autoSubmit,
                                        clipTitle = "Quick Phrase",
                                        successMsg = if (phrase.autoSubmit) "已发送：${phrase.label}" else "已填入：${phrase.label}",
                                        fallbackMsg = "已复制「${phrase.label}」，请点输入框粘贴"
                                    )
                                },
                                label = {
                                    Text(
                                        text = phrase.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = cs.primary.copy(alpha = 0.12f),
                                    labelColor = cs.primary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = false,
                                    borderColor = cs.primary.copy(alpha = 0.38f)
                                )
                            )
                        }

                        for (cmd in AntigravityConfig.QUICK_COMMANDS) {
                            FilterChip(
                                selected = false,
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    val compactTarget = if (cmd.autoSubmit && cmd.command.trim().equals("/compact", ignoreCase = true)) {
                                        latestUsageState.activeConversation
                                    } else {
                                        null
                                    }
                                    val prefix = if (cmd.autoSubmit) "已发送 " else "已填入 "
                                    dispatchPromptToWebView(
                                        prompt = cmd.command,
                                        autoSubmit = cmd.autoSubmit,
                                        clipTitle = "Slash Command",
                                        successMsg = "$prefix${cmd.label}",
                                        fallbackMsg = "已复制「${cmd.command}」，请点输入框粘贴",
                                        markCompactConv = compactTarget
                                    )
                                },
                                label = {
                                    Text(
                                        text = cmd.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = if (cmd.label.startsWith("/")) FontFamily.Monospace else FontFamily.Default
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = cs.surfaceVariant,
                                    labelColor = if (cmd.autoSubmit) AgyEmeraldOnline else cs.onSurface
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = false,
                                    borderColor = if (cmd.autoSubmit) AgyEmeraldOnline.copy(alpha = 0.45f) else cs.outline
                                )
                            )
                        }

                        SuggestionChip(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                showPhraseManagerDialog = true
                            },
                            label = {
                                Text(
                                    text = "常用语",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = cs.onSurfaceVariant
                                )
                            },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = cs.surfaceVariant,
                                labelColor = cs.onSurfaceVariant
                            ),
                            border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.6f))
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            key(webViewGeneration) {
                val loadTarget = remember(webViewGeneration) {
                    if (webViewGeneration == 0) initialUrl else currentUrl
                }
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val lastLinkMenuAtMs = java.util.concurrent.atomic.AtomicLong(0L)
                        val showLinkActionDialog: (String) -> Unit = { rawLink ->
                            val cleanUrl = rawLink.trim()
                            val nowLinkMs = System.currentTimeMillis()
                            val prevLinkMs = lastLinkMenuAtMs.get()
                            if (cleanUrl.isNotEmpty() && (nowLinkMs - prevLinkMs) >= 500L) {
                                lastLinkMenuAtMs.set(nowLinkMs)
                                val isWeb = cleanUrl.startsWith("https://", ignoreCase = true) ||
                                    cleanUrl.startsWith("http://", ignoreCase = true)
                                val items = if (isWeb) {
                                    arrayOf("复制链接地址", "在浏览器中打开", "分享链接")
                                } else {
                                    arrayOf("复制链接地址", "分享链接")
                                }
                                android.app.AlertDialog.Builder(ctx)
                                    .setTitle(cleanUrl)
                                    .setItems(items) { _, which ->
                                        when (items[which]) {
                                            "复制链接地址" -> {
                                                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.setPrimaryClip(ClipData.newPlainText("Link", cleanUrl))
                                                Toast.makeText(ctx, "已复制链接", Toast.LENGTH_SHORT).show()
                                            }
                                            "在浏览器中打开" -> {
                                                try {
                                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)))
                                                } catch (_: Exception) {
                                                    Toast.makeText(ctx, "无法打开该链接", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                            "分享链接" -> {
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, cleanUrl)
                                                }
                                                ctx.startActivity(Intent.createChooser(shareIntent, "分享链接"))
                                            }
                                        }
                                    }
                                    .show()
                            }
                        }
                        val webView = AntigravityWebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setBackgroundColor(
                                AndroidColor.parseColor(if (isDarkTheme) "#0B0F19" else "#F8FAFC")
                            )
                            isFocusable = true
                            isFocusableInTouchMode = true
                            isLongClickable = true
                            isHapticFeedbackEnabled = true
                            setOnLongClickListener { view ->
                                val wv = view as? WebView ?: return@setOnLongClickListener false
                                val hit = wv.hitTestResult
                                val isLink = hit.type == WebView.HitTestResult.SRC_ANCHOR_TYPE ||
                                    hit.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE
                                if (!isLink) return@setOnLongClickListener false

                                val directUrl = hit.extra?.trim().orEmpty()
                                if (directUrl.isNotEmpty() && hit.type == WebView.HitTestResult.SRC_ANCHOR_TYPE) {
                                    showLinkActionDialog(directUrl)
                                    return@setOnLongClickListener true
                                }
                                val hrefHandler = Handler(Looper.getMainLooper()) { msg ->
                                    val resolved = msg.data?.getString("url")?.trim().orEmpty()
                                        .ifEmpty { directUrl }
                                    if (resolved.isNotEmpty()) {
                                        showLinkActionDialog(resolved)
                                    }
                                    true
                                }
                                wv.requestFocusNodeHref(hrefHandler.obtainMessage())
                                true
                            }
                            setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, !keepAliveEnabled)
                        }

                        val cookieManager = CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(webView, true)

                        val defaultUa = WebSettings.getDefaultUserAgent(ctx)
                        webView.settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            loadsImagesAutomatically = true
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            useWideViewPort = true
                            loadWithOverviewMode = desktopMode
                            setSupportZoom(true)
                            builtInZoomControls = true
                            displayZoomControls = false
                            cacheMode = WebSettings.LOAD_DEFAULT
                            mediaPlaybackRequiresUserGesture = false
                            allowFileAccess = true
                            allowContentAccess = true
                            setSupportMultipleWindows(false)
                            javaScriptCanOpenWindowsAutomatically = true
                            userAgentString = if (desktopMode) {
                                AntigravityConfig.DESKTOP_CHROME_USER_AGENT
                            } else {
                                AntigravityConfig.buildSanitizedUserAgent(defaultUa)
                            }
                        }

                        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
                            try {
                                WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.settings, true)
                            } catch (_: Exception) {
                            }
                        }

                        // 拆分注册 3 个独立的 document-start 脚本，避免合并后逼近 Android Binder 1MB 上限；
                        // 放开 setOf("*") 以覆盖 antigravity.google.com/r/... 内嵌的跨域/沙箱 iframe，
                        // 安全隔离由各脚本首行域名白名单 + AntigravityBridge.isOfficialTopUrl() 强制把关（严格排除 accounts.google.com 等登录页）。
                        val allOriginRules = setOf("*")
                        val nativeScriptHandler: ScriptHandler? = if (
                            WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
                        ) {
                            runCatching {
                                WebViewCompat.addDocumentStartJavaScript(
                                    webView,
                                    AntigravityConfig.buildDocumentStartScript(cleanWebRtcMode),
                                    allOriginRules
                                )
                            }.getOrNull()
                        } else {
                            null
                        }
                        val zhDocStartBody = ChineseLocalizationLoader.buildDocumentStartScript(ctx)
                        val zhScriptHandler: ScriptHandler? = if (
                            zhDocStartBody.isNotBlank() &&
                            WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
                        ) {
                            runCatching {
                                WebViewCompat.addDocumentStartJavaScript(
                                    webView,
                                    zhDocStartBody,
                                    allOriginRules
                                )
                            }.getOrNull()
                        } else {
                            null
                        }
                        val obsDocStartBody = SessionObserverLoader.buildDocumentStartScript(ctx)
                        val obsScriptHandler: ScriptHandler? = if (
                            obsDocStartBody.isNotBlank() &&
                            WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
                        ) {
                            runCatching {
                                WebViewCompat.addDocumentStartJavaScript(
                                    webView,
                                    obsDocStartBody,
                                    allOriginRules
                                )
                            }.getOrNull()
                        } else {
                            null
                        }
                        val scriptHandlers = listOfNotNull(nativeScriptHandler, zhScriptHandler, obsScriptHandler)
                        val scriptHandler: ScriptHandler? = nativeScriptHandler
                        docStartDiag = "native:${nativeScriptHandler != null},zh:${zhScriptHandler != null},obs:${obsScriptHandler != null}"

                        var lastDispatchedBlobUrl = ""
                        var lastDispatchedBlobAtMs = 0L
                        val lastHandledBlobAtMs = AtomicLong(0L)
                        val lastSavedDownloadAtMs = AtomicLong(0L)
                        val activeBlobTransfers = AtomicInteger(0)

                        val bridge = object {
                            @JavascriptInterface
                            fun exitFullscreen() {
                                webView.post { applyFullscreen(false) }
                            }

                            @JavascriptInterface
                            fun toggleFullscreen() {
                                webView.post { applyFullscreen(!immersiveMode) }
                            }

                            @JavascriptInterface
                            fun onWebToolbarMountState(mounted: Boolean) {
                                webView.post { webToolbarMounted = mounted }
                            }

                            @JavascriptInterface
                            fun copyToClipboard(text: String) {
                                webView.post {
                                    try {
                                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("Antigravity", text))
                                    } catch (_: Exception) {
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun onLinkLongPressed(url: String) {
                                webView.post {
                                    showLinkActionDialog(url)
                                }
                            }

                            @JavascriptInterface
                            fun markBlobHandled(blobUrl: String) {
                                val nowHandled = System.currentTimeMillis()
                                lastHandledBlobAtMs.set(nowHandled)
                                webView.post {
                                    if (blobUrl != lastDispatchedBlobUrl ||
                                        nowHandled - lastDispatchedBlobAtMs >= 5_000L
                                    ) {
                                        Toast.makeText(ctx, "正在准备下载…", Toast.LENGTH_SHORT).show()
                                    }
                                    lastDispatchedBlobUrl = blobUrl
                                    lastDispatchedBlobAtMs = nowHandled
                                }
                            }

                            @JavascriptInterface
                            fun saveBase64Download(dataUrl: String, fileName: String, mimeType: String) {
                                val nowSaved = System.currentTimeMillis()
                                lastSavedDownloadAtMs.set(nowSaved)
                                activeBlobTransfers.incrementAndGet()
                                saveBase64ToDownloads(ctx, dataUrl, fileName, mimeType) { ok ->
                                    if (ok) {
                                        lastSavedDownloadAtMs.set(System.currentTimeMillis())
                                    }
                                    activeBlobTransfers.decrementAndGet()
                                }
                            }

                            @JavascriptInterface
                            fun onBlobDownloadError(message: String) {
                                webView.postDelayed({
                                    val nowErrMs = System.currentTimeMillis()
                                    if (!DownloadFileNameResolver.shouldSuppressSpuriousBlobError(
                                            nowMs = nowErrMs,
                                            lastHandledBlobAtMs = lastHandledBlobAtMs.get(),
                                            lastSavedDownloadAtMs = lastSavedDownloadAtMs.get(),
                                            activeBlobTransfers = activeBlobTransfers.get()
                                        )
                                    ) {
                                        Toast.makeText(ctx, "下载失败：$message", Toast.LENGTH_LONG).show()
                                    }
                                }, 1_800L)
                            }

                            @JavascriptInterface
                            fun onUrlChanged(url: String) {
                                if (url.startsWith("https://", ignoreCase = true) ||
                                    url.startsWith("http://", ignoreCase = true)
                                ) {
                                    latestTopUrlRef.set(url)
                                    webView.post {
                                        if (webViewInstance === webView) {
                                            currentUrl = url
                                            canGoBack = webView.canGoBack()
                                            canGoForward = webView.canGoForward()
                                        }
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun onUsageUpdate(payloadJson: String) {
                                webView.post {
                                    if (webViewInstance !== webView) return@post
                                    val nowMs = System.currentTimeMillis()
                                    val prev = usageState
                                    val compactCid = UsageStatsParser.extractCompactTriggeredConvId(
                                        payloadJson,
                                        prev.activeConversationId
                                    )
                                    if (compactCid != null) {
                                        val snap = prev.conversations[compactCid]
                                        markConvCompactedAndPersist(
                                            compactCid,
                                            nowMs,
                                            snap?.generationCount ?: 0,
                                            snap?.estimatedContextTokens ?: 0L
                                        )
                                    }
                                    val merged = UsageStatsParser.mergeFromBridgeJson(prev, payloadJson, nowMs)
                                    usageState = merged
                                    if (UsageStatsParser.isLiveGenMetaPayload(payloadJson)) {
                                        val newlyLiveMap = merged.conversations.filter { (_, snap) ->
                                            val old = prev.conversations[snap.conversationId]
                                            snap.estimatedContextTokens > 0L &&
                                                snap.contextSource.equals("gen_meta", ignoreCase = true) &&
                                                (old == null || old != snap)
                                        }
                                        if (newlyLiveMap.isNotEmpty()) {
                                            liveContextConvIds = liveContextConvIds + newlyLiveMap.keys
                                            val reconciled = AutoCompactPolicy.reconcileLedger(
                                                ledger = latestAutoCompactLedger,
                                                conversations = newlyLiveMap,
                                                thresholdTokens = autoCompactThreshold,
                                                nowMs = nowMs
                                            )
                                            if (reconciled != latestAutoCompactLedger) {
                                                autoCompactLedger = reconciled
                                                prefs.setAutoCompactLedger(reconciled)
                                            }
                                        }
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun onAutoCompactResult(status: String) {
                                webView.post {
                                    if (webViewInstance !== webView) return@post
                                    autoCompactRelaySeq += 1
                                    autoCompactRelaySignal = autoCompactRelaySeq to status
                                    lastAutoCompactStatus = status
                                    if (status == "AUTO_COMPACT_SENT" || status == "ALREADY_COMPACTED_DOM") {
                                        val activeNow = latestUsageState.activeConversation
                                        if (activeNow != null && activeNow.conversationId.isNotBlank()) {
                                            markConvCompactedAndPersist(
                                                activeNow.conversationId,
                                                System.currentTimeMillis(),
                                                activeNow.generationCount,
                                                activeNow.estimatedContextTokens
                                            )
                                        }
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun openUsageSheet() {
                                webView.post {
                                    showUsageSheet = true
                                }
                            }

                            @JavascriptInterface
                            fun onRemoteSessionStuck(reason: String) {
                                webView.post {
                                    latestOnRemoteSessionStuck(reason)
                                }
                            }

                            @JavascriptInterface
                            fun onRemoteSessionHealthy() {
                                webView.post {
                                    latestOnRemoteSessionHealthy()
                                }
                            }

                            @JavascriptInterface
                            fun onUserRequestedHostPicker() {
                                webView.post {
                                    latestOnUserRequestedHostPicker()
                                }
                            }

                            @JavascriptInterface
                            fun onDisconnectCardState(visible: Boolean) {
                                webView.post {
                                    latestOnDisconnectCardStateChanged(visible)
                                }
                            }

                            @JavascriptInterface
                            fun onAgentEvent(eventType: String, message: String) {
                                webView.post {
                                    latestOnAgentEvent(eventType, message)
                                }
                            }

                            @JavascriptInterface
                            fun isOfficialTopUrl(): Boolean {
                                val topUrl = latestTopUrlRef.get().orEmpty()
                                val h = runCatching { Uri.parse(topUrl).host?.lowercase() }.getOrNull() ?: ""
                                return h == AccountSessionGuard.PORTAL_HOST ||
                                    h == "antigravity.google" ||
                                    h.endsWith(".antigravity.google.com")
                            }

                            @JavascriptInterface
                            fun isChineseUiEnabled(): Boolean = prefs.isChineseUiEnabled()

                            @JavascriptInterface
                            fun getZhCnDictChunkCount(): Int = ChineseLocalizationLoader.getDictChunkCount(ctx)

                            @JavascriptInterface
                            fun getZhCnDictChunk(index: Int): String = ChineseLocalizationLoader.getDictChunk(ctx, index)

                            @JavascriptInterface
                            fun onZhCnDiag(diagJson: String) {
                                val sanitized = diagJson.take(512)
                                val frameKey = runCatching {
                                    org.json.JSONObject(sanitized).optString("frame", "unknown").ifBlank { "unknown" }
                                }.getOrDefault("unknown")
                                webView.post {
                                    zhCnDiagByFrame[frameKey] = sanitized
                                    latestZhCnDiag = zhCnDiagByFrame.entries.joinToString(" | ") { "${it.key}=${it.value}" }
                                }
                            }

                            @JavascriptInterface
                            fun onPromptCmdResult(cmdId: String, status: String) {
                                webView.post {
                                    completePromptDispatch(cmdId, status)
                                }
                            }

                            @JavascriptInterface
                            fun areBackgroundAlertsEnabled(): Boolean = prefs.isBackgroundAlertsEnabled()

                            @JavascriptInterface
                            fun isDangerHighlightEnabled(): Boolean = prefs.isDangerHighlightEnabled()
                        }
                        webView.addJavascriptInterface(bridge, "AntigravityBridge")

                        webView.setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                            if (url.isNullOrBlank()) return@setDownloadListener
                            val safeMime = mimetype ?: ""
                            val guessedName = URLUtil.guessFileName(url, contentDisposition, safeMime)

                            if (url.startsWith("blob:", ignoreCase = true)) {
                                val nowBlobMs = System.currentTimeMillis()
                                if (url != lastDispatchedBlobUrl ||
                                    nowBlobMs - lastDispatchedBlobAtMs >= 10_000L
                                ) {
                                    lastDispatchedBlobUrl = url
                                    lastDispatchedBlobAtMs = nowBlobMs
                                    Toast.makeText(ctx, "正在准备下载…", Toast.LENGTH_SHORT).show()
                                    webView.post {
                                        webView.evaluateJavascript(
                                            AntigravityConfig.buildBlobDownloadScript(url, guessedName, safeMime),
                                            null
                                        )
                                    }
                                }
                                return@setDownloadListener
                            }

                            if (url.startsWith("data:", ignoreCase = true)) {
                                Toast.makeText(ctx, "正在保存 $guessedName…", Toast.LENGTH_SHORT).show()
                                saveBase64ToDownloads(ctx, url, guessedName, safeMime)
                                return@setDownloadListener
                            }

                            if (!url.startsWith("http://", ignoreCase = true) &&
                                !url.startsWith("https://", ignoreCase = true)
                            ) {
                                try {
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                } catch (_: Exception) {
                                    Toast.makeText(ctx, "不支持的下载链接", Toast.LENGTH_SHORT).show()
                                }
                                return@setDownloadListener
                            }

                            try {
                                val downloadsDir = Environment.getExternalStoragePublicDirectory(
                                    Environment.DIRECTORY_DOWNLOADS
                                )
                                val (resolvedName, resolvedMime) = DownloadFileNameResolver.resolveFileNameAndMime(
                                    rawName = guessedName,
                                    contentDisposition = contentDisposition,
                                    url = url,
                                    rawMime = safeMime,
                                    isApkContent = false
                                )
                                var finalName = resolvedName
                                val existingFile = File(downloadsDir, finalName)
                                if (existingFile.exists() || finalName.endsWith(".apk", ignoreCase = true)) {
                                    val dotIdx = finalName.lastIndexOf('.')
                                    finalName = if (dotIdx > 0) {
                                        "${finalName.substring(0, dotIdx)}_${System.currentTimeMillis()}.${finalName.substring(dotIdx + 1)}"
                                    } else {
                                        "${finalName}_${System.currentTimeMillis()}"
                                    }
                                }

                                val request = DownloadManager.Request(Uri.parse(url)).apply {
                                    if (resolvedMime.isNotBlank()) {
                                        setMimeType(resolvedMime)
                                    }
                                    val cookie = CookieManager.getInstance().getCookie(url)
                                    if (!cookie.isNullOrBlank()) {
                                        addRequestHeader("cookie", cookie)
                                    }
                                    if (!userAgent.isNullOrBlank()) {
                                        addRequestHeader("User-Agent", userAgent)
                                    }
                                    setDescription("Downloading file from Antigravity")
                                    setTitle(finalName)
                                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, finalName)
                                }
                                val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                                dm.enqueue(request)
                                Toast.makeText(ctx, "正在下载 $finalName…", Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                try {
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                } catch (_: Exception) {
                                    Toast.makeText(
                                        ctx,
                                        "下载出错：${e.message ?: "无法发起下载"}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }

                        webView.webChromeClient = object : WebChromeClient() {
                            override fun onPermissionRequest(request: PermissionRequest?) {
                                if (request != null) {
                                    onWebPermissionRequest(request)
                                }
                            }

                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                                isLoading = newProgress < 100
                            }

                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                if (!title.isNullOrBlank()) {
                                    pageTitle = title
                                }
                            }

                            override fun onShowFileChooser(
                                webView: WebView?,
                                filePathCallback: ValueCallback<Array<Uri>>,
                                fileChooserParams: FileChooserParams?
                            ): Boolean {
                                return onShowFileChooser(filePathCallback, fileChooserParams)
                            }
                        }

                        fun injectOfficialPageEnhancements(targetView: WebView?, targetUrl: String?) {
                            if (targetView == null) return
                            val parsedUri = runCatching { Uri.parse(targetUrl ?: "") }.getOrNull()
                            val host = parsedUri?.host?.lowercase() ?: ""
                            val isOfficialHost = host == AccountSessionGuard.PORTAL_HOST ||
                                host == "antigravity.google" ||
                                host.endsWith(".antigravity.google.com")
                            if (!isOfficialHost) return

                            if (host == AccountSessionGuard.PORTAL_HOST) {
                                val path = parsedUri?.path.orEmpty()
                                val resolvedIdx = AccountSessionGuard.extractAccountIndex(targetUrl)
                                val isResolvedPortal = resolvedIdx != null ||
                                    (path.length > 1 &&
                                        !path.startsWith("/oauth") &&
                                        !path.startsWith("/continue") &&
                                        !path.startsWith("/signin"))
                                if (isResolvedPortal) {
                                    pendingAccountSwitch = false
                                }
                                val lockedIdx = prefs.getLockedAccountIndex() ?: resolvedIdx ?: 0
                                lockedAccountIndexState = lockedIdx
                                targetView.evaluateJavascript(AccountSessionGuard.buildSessionLockJs(lockedIdx), null)
                            }

                            val zhEnabledNow = prefs.isChineseUiEnabled()
                            val zhScript = if (zhEnabledNow) {
                                ChineseLocalizationLoader.buildInjectionScript(ctx, true)
                            } else {
                                ChineseLocalizationLoader.buildToggleScript(false)
                            }
                            if (zhScript.isNotBlank()) {
                                val runExisting = if (zhEnabledNow) {
                                    ChineseLocalizationLoader.buildToggleScript(true)
                                } else {
                                    ChineseLocalizationLoader.buildToggleScript(false)
                                }
                                targetView.evaluateJavascript(
                                    "if (window.__agyZhCnInstalled) { $runExisting } else { $zhScript }",
                                    null
                                )
                            }
                            if (zhEnabledNow) {
                                val rescanDelays = longArrayOf(400L, 1_500L, 3_500L)
                                for (delayMs in rescanDelays) {
                                    targetView.postDelayed({
                                        if (webViewInstance === targetView && prefs.isChineseUiEnabled()) {
                                            targetView.evaluateJavascript(ChineseLocalizationLoader.buildRescanScript(true), null)
                                        }
                                    }, delayMs)
                                }
                            }

                            val alertsNow = prefs.isBackgroundAlertsEnabled()
                            val dangerNow = prefs.isDangerHighlightEnabled()
                            if (alertsNow || dangerNow) {
                                val obsScript = SessionObserverLoader.buildInjectionScript(
                                    ctx,
                                    alertsEnabled = alertsNow,
                                    dangerHighlightEnabled = dangerNow
                                )
                                if (obsScript.isNotBlank()) {
                                    targetView.evaluateJavascript(obsScript, null)
                                }
                            }
                        }

                        webView.webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                webToolbarMounted = false
                                latestOnPageNavigationStarted()
                                if (!url.isNullOrBlank()) {
                                    latestTopUrlRef.set(url)
                                    currentUrl = url
                                }
                                canGoBack = view?.canGoBack() == true
                                canGoForward = view?.canGoForward() == true
                            }

                            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                                super.doUpdateVisitedHistory(view, url, isReload)
                                if (!url.isNullOrBlank()) {
                                    latestTopUrlRef.set(url)
                                    currentUrl = url
                                }
                                canGoBack = view?.canGoBack() == true
                                canGoForward = view?.canGoForward() == true
                                injectOfficialPageEnhancements(view, url)
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                isLoading = false
                                if (!url.isNullOrBlank()) {
                                    latestTopUrlRef.set(url)
                                    currentUrl = url
                                }
                                canGoBack = view?.canGoBack() == true
                                canGoForward = view?.canGoForward() == true
                                if (view?.settings?.cacheMode == WebSettings.LOAD_NO_CACHE) {
                                    view.settings.cacheMode = WebSettings.LOAD_DEFAULT
                                }
                                if (view != null && AntigravityConfig.isHostPickerPortalUrl(url)) {
                                    onHostPickerPageLoaded(view)
                                } else if (view != null && AntigravityConfig.isRemoteInstanceUrl(url)) {
                                    val readyScript = AntigravityConfig.buildCheckRemoteReadyOrCardScript()
                                    val checkDelays = longArrayOf(350L, 900L, 1_800L, 3_200L, 5_000L, 8_000L)
                                    for (dMs in checkDelays) {
                                        view.postDelayed({
                                            if (webViewInstance === view) {
                                                view.evaluateJavascript(readyScript) { raw ->
                                                    val st = raw?.trim()?.trim('"') ?: ""
                                                    if (st == "READY") {
                                                        latestOnRemoteReadyConfirmed()
                                                    } else if (st == "CARD") {
                                                        latestOnDisconnectCardStateChanged(true)
                                                    }
                                                }
                                            }
                                        }, dMs)
                                    }
                                    // Hard safety unmask after 10s if page finished loading without a disconnect card
                                    view.postDelayed({
                                        if (webViewInstance === view &&
                                            AntigravityConfig.isRemoteInstanceUrl(view.url) &&
                                            view.progress >= 100
                                        ) {
                                            view.evaluateJavascript(AntigravityConfig.buildCheckDisconnectedOverlayScript()) { raw ->
                                                val ov = raw?.trim()?.trim('"') ?: "CLEAR"
                                                if (ov == "CLEAR") {
                                                    latestOnRemoteReadyConfirmed()
                                                }
                                            }
                                        }
                                    }, 10_000L)
                                }
                                if (scriptHandler == null) {
                                    view?.evaluateJavascript(
                                        AntigravityConfig.buildDocumentStartScript(cleanWebRtcMode),
                                        null
                                    )
                                }
                                view?.evaluateJavascript(AntigravityConfig.buildSyncFullscreenScript(immersiveMode), null)
                                val initNowMs = System.currentTimeMillis()
                                val initSegments = UsageStatsFormatter.buildCompactPillSegments(usageState, initNowMs)
                                val (initLabel, initSev) = UsageStatsFormatter.buildCompactPillLabelFromSegments(initSegments)
                                view?.evaluateJavascript(
                                    AntigravityConfig.buildUpdateInlineUsagePillScript(
                                        enabled = showUsageHud && immersiveMode,
                                        label = initLabel,
                                        severity = initSev,
                                        segmentsJson = UsageStatsFormatter.compactPillSegmentsToJson(initSegments)
                                    ),
                                    null
                                )
                                view?.postDelayed({
                                    if (webViewInstance === view) {
                                        view.evaluateJavascript(
                                            AntigravityConfig.buildSyncFullscreenScript(immersiveMode),
                                            null
                                        )
                                    }
                                }, 600L)
                                view?.postDelayed({
                                    if (webViewInstance === view) {
                                        view.evaluateJavascript(
                                            AntigravityConfig.buildSyncFullscreenScript(immersiveMode),
                                            null
                                        )
                                    }
                                }, 1800L)
                                injectOfficialPageEnhancements(view, url)
                                CookieManager.getInstance().flush()
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                super.onReceivedError(view, request, error)
                                if (request == null || !request.isForMainFrame) return
                                val desc = error?.description?.toString() ?: "Connection failed"
                                if (desc.contains("ERR_ABORTED", ignoreCase = true)) return
                                connectionError = desc
                            }

                            override fun onReceivedSslError(
                                view: WebView?,
                                handler: SslErrorHandler?,
                                error: SslError?
                            ) {
                                handler?.cancel()
                                connectionError = "SSL Certificate Error: Connection is not trusted"
                            }

                            override fun onRenderProcessGone(
                                view: WebView?,
                                detail: RenderProcessGoneDetail?
                            ): Boolean {
                                latestOnPageNavigationStarted()
                                if (webViewInstance === view) {
                                    webViewInstance = null
                                }
                                if (view != null) {
                                    onWebViewDestroyed(view)
                                }
                                connectionError = null
                                onBumpWebViewGeneration()
                                return true
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView,
                                request: WebResourceRequest
                            ): Boolean {
                                val uri = request.url ?: return false
                                val scheme = uri.scheme?.lowercase() ?: ""
                                if (scheme == "http" || scheme == "https") {
                                    if (!request.isForMainFrame) return false
                                    val urlStr = uri.toString()
                                    val lockedIdx = prefs.getLockedAccountIndex() ?: 0
                                    val isRedirect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) request.isRedirect else false
                                    return when (
                                        val decision = AccountSessionGuard.evaluateNavigation(
                                            url = urlStr,
                                            lockedIndex = lockedIdx,
                                            isRedirect = isRedirect,
                                            pendingAccountSwitch = pendingAccountSwitch
                                        )
                                    ) {
                                        is NavDecision.ALLOW -> {
                                            if (uri.host?.equals(AccountSessionGuard.PORTAL_HOST, ignoreCase = true) == true) {
                                                val path = uri.path.orEmpty()
                                                val isAuthPath = path.startsWith("/oauth") ||
                                                    path.startsWith("/continue") ||
                                                    path.startsWith("/signin")
                                                if (!isAuthPath) {
                                                    val idx = AccountSessionGuard.extractAccountIndex(urlStr)
                                                    if (pendingAccountSwitch) {
                                                        if (idx != null) {
                                                            prefs.setLockedAccountIndex(idx)
                                                            lockedAccountIndexState = idx
                                                        }
                                                        pendingAccountSwitch = false
                                                    } else if (!isRedirect && idx != null && (idx > 0 || prefs.getLockedAccountIndex() == null)) {
                                                        prefs.setLockedAccountIndex(idx)
                                                        lockedAccountIndexState = idx
                                                    }
                                                }
                                            }
                                            false
                                        }
                                        is NavDecision.REDIRECT -> {
                                            val targetUri = runCatching { Uri.parse(decision.targetUrl) }.getOrNull()
                                            val targetPath = targetUri?.path.orEmpty()
                                            if (targetUri?.host?.equals(AccountSessionGuard.PORTAL_HOST, ignoreCase = true) == true &&
                                                !targetPath.startsWith("/oauth") &&
                                                !targetPath.startsWith("/continue") &&
                                                !targetPath.startsWith("/signin")
                                            ) {
                                                val targetIdx = AccountSessionGuard.extractAccountIndex(decision.targetUrl)
                                                if (pendingAccountSwitch) {
                                                    if (targetIdx != null) {
                                                        prefs.setLockedAccountIndex(targetIdx)
                                                        lockedAccountIndexState = targetIdx
                                                    }
                                                    pendingAccountSwitch = false
                                                } else if (!isRedirect && targetIdx != null && targetIdx > 0 && targetIdx != lockedIdx) {
                                                    prefs.setLockedAccountIndex(targetIdx)
                                                    lockedAccountIndexState = targetIdx
                                                }
                                            }
                                            if (view.url != decision.targetUrl) {
                                                view.loadUrl(decision.targetUrl)
                                            }
                                            true
                                        }
                                    }
                                }
                                try {
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                } catch (_: Exception) {
                                }
                                return true
                            }
                        }

                        latestTopUrlRef.set(loadTarget)
                        webView.loadUrl(loadTarget)
                        webViewInstance = webView
                        onWebViewCreated(webView, scriptHandlers)
                        webView
                    },
                    onRelease = { wv ->
                        if (webViewInstance === wv) {
                            webViewInstance = null
                        }
                        onWebViewDestroyed(wv)
                    }
                )
            }

            // Seamless Remote Session Reconnecting Mask (covers all boot, "Instance disconnected" & unrequested "/remote" stages)
            AnimatedVisibility(
                visible = showReconnectingMask,
                modifier = Modifier.zIndex(10f),
                enter = EnterTransition.None,
                exit = fadeOut()
            ) {
                val maskInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(cs.background)
                        .clickable(
                            interactionSource = maskInteraction,
                            indication = null,
                            onClick = {}
                        )
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = cs.surface),
                        border = BorderStroke(1.dp, cs.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(38.dp),
                                color = cs.primary,
                                strokeWidth = 3.dp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (hasNetworkOnline) {
                                    "正在重连远程会话"
                                } else {
                                    "等待网络连接"
                                },
                                color = cs.onSurface,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (hasNetworkOnline) {
                                    "正在自动恢复当前在线会话…"
                                } else {
                                    "恢复 Wi-Fi 或移动网络后将自动续接会话。"
                                },
                                color = cs.onSurfaceVariant,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        onSwitchInstance()
                                    },
                                    modifier = Modifier.weight(1f),
                                    border = BorderStroke(1.dp, cs.outline)
                                ) {
                                    Text("切换设备", fontSize = 13.sp)
                                }
                                Button(
                                    onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        onForceReconnect()
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = cs.primary,
                                        contentColor = cs.onPrimary
                                    )
                                ) {
                                    Text("立即重连", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onDismissMask()
                                }
                            ) {
                                Text(
                                    text = "显示底层网页",
                                    color = cs.onSurfaceVariant,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            // Offline / Unreachable Overlay
            AnimatedVisibility(
                visible = connectionError != null,
                modifier = Modifier.zIndex(11f),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(cs.background.copy(alpha = 0.96f))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = cs.surface),
                        border = BorderStroke(1.dp, cs.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WifiOff,
                                contentDescription = null,
                                tint = AgyDanger,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "无法连接到 Antigravity",
                                color = cs.onSurface,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = currentUrl,
                                color = cs.primary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = connectionError ?: "目标节点暂不可达",
                                color = cs.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        connectionError = null
                                        onUserRequestedHostPicker()
                                        webViewInstance?.loadUrl(AntigravityConfig.OFFICIAL_PORTAL_URL)
                                    },
                                    modifier = Modifier.weight(1f),
                                    border = BorderStroke(1.dp, cs.outline)
                                ) {
                                    Text("回到首页", fontSize = 13.sp)
                                }
                                Button(
                                    onClick = {
                                        connectionError = null
                                        webViewInstance?.reload()
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = cs.primary,
                                        contentColor = cs.onPrimary
                                    )
                                ) {
                                    Text("重试", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomPromptDialog) {
        AlertDialog(
            onDismissRequest = { showCustomPromptDialog = false },
            containerColor = cs.surface,
            titleContentColor = cs.onSurface,
            textContentColor = cs.onSurface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardCommandKey,
                        contentDescription = null,
                        tint = cs.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "发送指令 / 常用语",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            text = {
                Column {
                    Text(
                        text = "输入指令或斜杠命令，将直接填入当前 Antigravity 对话输入框并发送：",
                        color = cs.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = customPromptText,
                        onValueChange = { customPromptText = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text("例如：/plan 修复登录超时问题", color = cs.onSurfaceVariant)
                        },
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = cs.primary,
                            unfocusedBorderColor = cs.outline,
                            focusedTextColor = cs.onSurface,
                            unfocusedTextColor = cs.onSurface
                        )
                    )
                    if (customPhrases.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (phrase in customPhrases) {
                                AssistChip(
                                    onClick = { customPromptText = phrase.prompt },
                                    label = { Text(phrase.label, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toSend = customPromptText.trim()
                        customPromptText = ""
                        showCustomPromptDialog = false
                        if (toSend.isNotEmpty()) {
                            val compactTarget = if (toSend.equals("/compact", ignoreCase = true)) {
                                latestUsageState.activeConversation
                            } else {
                                null
                            }
                            dispatchPromptToWebView(
                                prompt = toSend,
                                autoSubmit = true,
                                clipTitle = "Prompt",
                                successMsg = "已发送指令",
                                fallbackMsg = "已复制到剪贴板，请点输入框粘贴",
                                delayMs = 150L,
                                markCompactConv = compactTarget
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary
                    )
                ) {
                    Text("立即发送", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showCustomPromptDialog = false
                        showPhraseManagerDialog = true
                    }) {
                        Text("管理常用语", color = cs.primary)
                    }
                    TextButton(onClick = { showCustomPromptDialog = false }) {
                        Text("取消", color = cs.onSurfaceVariant)
                    }
                }
            }
        )
    }

    if (showPhraseManagerDialog) {
        var newLabel by remember { mutableStateOf("") }
        var newPrompt by remember { mutableStateOf("") }
        var newAutoSubmit by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showPhraseManagerDialog = false },
            containerColor = cs.surface,
            titleContentColor = cs.onSurface,
            textContentColor = cs.onSurface,
            title = {
                Text("管理快捷常用语", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (customPhrases.isEmpty()) {
                        Text("暂无自定义常用语，可在下方添加。", fontSize = 12.sp, color = cs.onSurfaceVariant)
                    } else {
                        customPhrases.forEachIndexed { idx, phrase ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = cs.surfaceVariant.copy(alpha = 0.7f),
                                border = BorderStroke(0.5.dp, cs.outline.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (phrase.autoSubmit) "${phrase.label}（点按即发送）" else "${phrase.label}（点按仅填入）",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.onSurface
                                        )
                                        Text(
                                            text = phrase.prompt,
                                            fontSize = 11.sp,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val updated = customPhrases.toMutableList().apply { removeAt(idx) }
                                            customPhrases = updated
                                            prefs.setCustomQuickPhrases(updated)
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "删除",
                                            tint = AgyDanger,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("新增一条常用语", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = cs.primary)
                    OutlinedTextField(
                        value = newLabel,
                        onValueChange = { newLabel = it.take(24) },
                        label = { Text("按钮短名（如：审阅代码）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPrompt,
                        onValueChange = { newPrompt = it.take(400) },
                        label = { Text("完整提示词内容") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { newAutoSubmit = !newAutoSubmit },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.Checkbox(
                            checked = newAutoSubmit,
                            onCheckedChange = { newAutoSubmit = it }
                        )
                        Text("点击快捷按钮后直接自动发送", fontSize = 12.sp, color = cs.onSurface)
                    }
                    Button(
                        onClick = {
                            val lbl = newLabel.trim()
                            val pmt = newPrompt.trim()
                            if (lbl.isNotEmpty() && pmt.isNotEmpty()) {
                                val updated = customPhrases + QuickPhrase(lbl, pmt, newAutoSubmit)
                                customPhrases = updated
                                prefs.setCustomQuickPhrases(updated)
                                newLabel = ""
                                newPrompt = ""
                                newAutoSubmit = false
                                Toast.makeText(context, "已添加到快捷栏", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "请填写按钮短名和完整内容", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("添加常用语")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPhraseManagerDialog = false }) {
                    Text("完成")
                }
            }
        )
    }

    if (showAccountSwitcherDialog) {
        var aliasTargetIdx by remember { mutableIntStateOf(lockedAccountIndexState) }
        var aliasDraft by remember { mutableStateOf(accountAliases[lockedAccountIndexState] ?: "") }

        AlertDialog(
            onDismissRequest = { showAccountSwitcherDialog = false },
            containerColor = cs.surface,
            titleContentColor = cs.onSurface,
            textContentColor = cs.onSurface,
            title = {
                Text("切换与锁定 Google 账号", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "当前锁定索引：/u/$lockedAccountIndexState（点击下方索引可直接切换并防跳回）",
                        fontSize = 12.sp,
                        color = cs.onSurfaceVariant
                    )
                    for (idx in 0..3) {
                        val selected = idx == lockedAccountIndexState
                        val alias = accountAliases[idx]
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    lockedAccountIndexState = idx
                                    prefs.setLockedAccountIndex(idx)
                                    pendingAccountSwitch = false
                                    showAccountSwitcherDialog = false
                                    webViewInstance?.loadUrl(AccountSessionGuard.buildAccountPortalUrl(idx))
                                    Toast.makeText(context, "已切换并锁定为 /u/$idx", Toast.LENGTH_SHORT).show()
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) cs.primary.copy(alpha = 0.14f) else cs.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) cs.primary else cs.outline.copy(alpha = 0.4f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (alias.isNullOrBlank()) "账号位 /u/$idx" else "/u/$idx · $alias",
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) cs.primary else cs.onSurface
                                    )
                                    Text(
                                        text = if (idx == 0) "默认主账号槽位" else "第 ${idx + 1} 个已登录 Google 账号",
                                        fontSize = 10.sp,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        aliasTargetIdx = idx
                                        aliasDraft = accountAliases[idx] ?: ""
                                    }
                                ) {
                                    Text("备注", fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = aliasDraft,
                            onValueChange = { aliasDraft = it.take(16) },
                            label = { Text("给 /u/$aliasTargetIdx 设备注") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val nextMap = accountAliases.toMutableMap()
                                val clean = aliasDraft.trim()
                                if (clean.isEmpty()) nextMap.remove(aliasTargetIdx) else nextMap[aliasTargetIdx] = clean
                                accountAliases = nextMap
                                prefs.setAccountAliases(nextMap)
                                Toast.makeText(context, "已保存 /u/$aliasTargetIdx 备注", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Text("保存", fontSize = 12.sp)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            showAccountSwitcherDialog = false
                            pendingAccountSwitch = true
                            val chooserUrl =
                                "https://${AccountSessionGuard.ACCOUNTS_HOST}/AccountChooser?continue=" +
                                    URLEncoder.encode(AccountSessionGuard.DEFAULT_PORTAL_URL, "UTF-8")
                            webViewInstance?.loadUrl(chooserUrl)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("打开 Google 官方账号选择器（新增/切换）", fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAccountSwitcherDialog = false }) {
                    Text("关闭")
                }
            }
        )
    }

    if (showUpdateDialog) {
        val release = availableUpdateRelease
        val (dlBytes, totalBytes) = downloadProgress
        val progressFraction = if (totalBytes > 0L) (dlBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
        AlertDialog(
            onDismissRequest = {
                if (!isDownloadingApk) {
                    showUpdateDialog = false
                }
            },
            title = {
                Text(
                    if (release != null) "发现新版本 v${release.versionName}" else "应用更新检查",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "当前已安装版本：v${installedVersion.versionName}（构建号 ${installedVersion.versionCode}）",
                        fontSize = 12.sp,
                        color = cs.onSurfaceVariant
                    )
                    if (isCheckingUpdate) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("正在查询 GitHub Release 最新版本...", fontSize = 13.sp)
                        }
                    }
                    if (!updateErrorText.isNullOrBlank()) {
                        Text(
                            updateErrorText!!,
                            fontSize = 12.sp,
                            color = AgyDanger
                        )
                    } else if (!updateStatusText.isNullOrBlank() && release == null && !isCheckingUpdate) {
                        Text(
                            updateStatusText!!,
                            fontSize = 13.sp,
                            color = AgyEmeraldOnline,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (release != null) {
                        val sizeText = if (release.sizeBytes > 0L) {
                            " · 包体 ${CacheMaintenance.formatCacheSize(release.sizeBytes)}"
                        } else {
                            ""
                        }
                        Text(
                            "最新版本：v${release.versionName}" +
                                (if (release.versionCode > 0L) "（构建号 ${release.versionCode}）" else "") +
                                sizeText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = cs.primary
                        )
                        val shaPreview = AppUpdater.normalizeSha256(release.sha256)
                        Text(
                            if (shaPreview != null) {
                                "SHA-256 校验：${shaPreview.take(12)}...${shaPreview.takeLast(8)}（安装前强校验）"
                            } else {
                                "提示：当前 Release 未附带 SHA-256 摘要，请点击下方按钮前往 GitHub 页面手动确认下载。"
                            },
                            fontSize = 11.sp,
                            color = cs.onSurfaceVariant
                        )
                        if (release.notes.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = cs.surfaceVariant.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    release.notes,
                                    modifier = Modifier.padding(10.dp),
                                    fontSize = 12.sp,
                                    color = cs.onSurface
                                )
                            }
                        }
                    }

                    if (isDownloadingApk) {
                        LinearProgressIndicator(
                            progress = { if (totalBytes > 0L) progressFraction else 0f },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            if (totalBytes > 0L) {
                                "正在下载并校验：${CacheMaintenance.formatCacheSize(dlBytes)} / ${CacheMaintenance.formatCacheSize(totalBytes)} (${(progressFraction * 100).toInt()}%)"
                            } else {
                                "正在下载：${CacheMaintenance.formatCacheSize(dlBytes)}..."
                            },
                            fontSize = 12.sp,
                            color = cs.onSurfaceVariant
                        )
                    } else if (downloadedApkFile != null && downloadedApkFile!!.exists()) {
                        Text(
                            "安装包已下载并通过 SHA-256 完整性校验，可直接调起系统安装。",
                            fontSize = 12.sp,
                            color = AgyEmeraldOnline
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = !autoCheckUpdatesEnabled
                                autoCheckUpdatesEnabled = next
                                prefs.setAutoCheckUpdatesEnabled(next)
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = autoCheckUpdatesEnabled,
                            onCheckedChange = { checked ->
                                autoCheckUpdatesEnabled = checked
                                prefs.setAutoCheckUpdatesEnabled(checked)
                            }
                        )
                        Text("启动时自动检查 GitHub 更新（每 6 小时）", fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                val readyApk = downloadedApkFile
                when {
                    readyApk != null && readyApk.exists() && !isDownloadingApk -> {
                        Button(
                            onClick = {
                                if (AppUpdater.canInstallPackages(context)) {
                                    showUpdateDialog = false
                                    runCatching {
                                        context.startActivity(AppUpdater.buildInstallApkIntent(context, readyApk))
                                    }.onFailure { err ->
                                        Toast.makeText(context, "无法启动安装器：${err.message}", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    awaitingInstallPermission = true
                                    Toast.makeText(context, "请开启“允许安装未知应用”后返回自动继续安装", Toast.LENGTH_LONG).show()
                                    runCatching {
                                        context.startActivity(AppUpdater.buildUnknownSourcesSettingsIntent(context))
                                    }.onFailure {
                                        awaitingInstallPermission = false
                                    }
                                }
                            }
                        ) {
                            Text(if (AppUpdater.canInstallPackages(context)) "立即安装" else "授权并安装")
                        }
                    }
                    release != null && !isDownloadingApk && AppUpdater.normalizeSha256(release.sha256) != null -> {
                        Button(
                            onClick = {
                                isDownloadingApk = true
                                updateErrorText = null
                                downloadProgress = 0L to release.sizeBytes
                                coroutineScope.launch {
                                    val dlRes = withContext(Dispatchers.IO) {
                                        AppUpdater.downloadAndVerifyApk(context, release) { read, total ->
                                            mainLooperHandler.post {
                                                downloadProgress = read to total
                                            }
                                        }
                                    }
                                    isDownloadingApk = false
                                    when (dlRes) {
                                        is OtaDownloadResult.ReadyToInstall -> {
                                            downloadedApkFile = dlRes.apkFile
                                            if (AppUpdater.canInstallPackages(context)) {
                                                showUpdateDialog = false
                                                runCatching {
                                                    context.startActivity(AppUpdater.buildInstallApkIntent(context, dlRes.apkFile))
                                                }.onFailure { err ->
                                                    Toast.makeText(context, "无法启动安装器：${err.message}", Toast.LENGTH_SHORT).show()
                                                }
                                            } else {
                                                awaitingInstallPermission = true
                                                Toast.makeText(context, "已下载并通过校验，请开启“允许安装来自此来源的应用”", Toast.LENGTH_LONG).show()
                                                runCatching {
                                                    context.startActivity(AppUpdater.buildUnknownSourcesSettingsIntent(context))
                                                }
                                            }
                                        }
                                        is OtaDownloadResult.Error -> {
                                            updateErrorText = dlRes.message
                                        }
                                    }
                                }
                            }
                        ) {
                            Text("下载并更新")
                        }
                    }
                    else -> {
                        Button(
                            enabled = !isCheckingUpdate && !isDownloadingApk,
                            onClick = { triggerManualUpdateCheck(true) }
                        ) {
                            Text("重新检查")
                        }
                    }
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (release != null && !isDownloadingApk) {
                        TextButton(
                            onClick = {
                                openInBrowser(context, release.releasePageUrl)
                            }
                        ) {
                            Text("浏览器打开")
                        }
                        if (release.versionCode > 0L) {
                            TextButton(
                                onClick = {
                                    prefs.setSkippedUpdateVersionCode(release.versionCode)
                                    showUpdateDialog = false
                                }
                            ) {
                                Text("忽略此版")
                            }
                        }
                    }
                    TextButton(
                        enabled = !isDownloadingApk,
                        onClick = { showUpdateDialog = false }
                    ) {
                        Text("关闭")
                    }
                }
            }
        )
    }

    if (showUsageSheet) {
        val activeNormId = usageState.activeConversation?.let {
            UsageStatsParser.normalizeConversationId(it.conversationId)
        } ?: ""
        UsageDetailsBottomSheet(
            state = usageState,
            showUsageHud = showUsageHud,
            autoCompactEnabled = autoCompactEnabled,
            autoCompactThresholdTokens = autoCompactThreshold,
            isActiveConvCompactedPending = activeNormId.isNotBlank() && activeNormId in autoCompactLedger,
            onDismiss = { showUsageSheet = false },
            onRefreshQuota = {
                val wv = webViewInstance
                if (wv != null) {
                    usageState = usageState.copy(quotaRefreshInFlight = true)
                    wv.evaluateJavascript(
                        AntigravityConfig.buildRefreshQuotaScript(force = true),
                        null
                    )
                }
            },
            onCompactChat = {
                showUsageSheet = false
                val activeBeforeManual = usageState.activeConversation
                dispatchPromptToWebView(
                    prompt = "/compact",
                    autoSubmit = true,
                    clipTitle = "Slash Command",
                    successMsg = "已发送 /compact 压缩指令",
                    fallbackMsg = "请先进入一个对话页面再执行 /compact",
                    delayMs = 150L,
                    markCompactConv = activeBeforeManual
                )
            },
            onSelectConversation = { convId ->
                showUsageSheet = false
                webViewInstance?.evaluateJavascript(
                    AntigravityConfig.buildOpenConversationScript(convId, null),
                    null
                )
            },
            onToggleHudVisible = { next ->
                showUsageHud = next
                prefs.setUsageHudVisible(next)
            },
            onToggleAutoCompact = { next ->
                autoCompactEnabled = next
                prefs.setAutoCompactEnabled(next)
            },
            onSelectAutoCompactThreshold = { next ->
                autoCompactThreshold = next
                prefs.setAutoCompactThresholdTokens(next)
            },
            onCopyDiagnostics = {
                val diag = usageState.diagnostics
                val active = usageState.activeConversation
                val nowMs = System.currentTimeMillis()
                val activeLocked = active != null &&
                    UsageStatsParser.normalizeConversationId(active.conversationId) in autoCompactLedger
                val summary = buildString {
                    appendLine("Antigravity Usage Diagnostics")
                    appendLine("activeConv=${usageState.activeConversationId.take(12)}, activeTitle=${active?.title ?: ""}")
                    appendLine("convs=${usageState.conversations.size}, quotaBuckets=${usageState.quotaBuckets.size}, convIds=[${usageState.conversations.keys.take(5).joinToString(",") { it.take(12) }}]")
                    appendLine("openDataChannels=${diag.openDataChannels}, dcTx=${diag.dcTxMsgs}, dcRx=${diag.dcRxMsgs}, pc=${diag.pcState}, ws=${diag.wsClose}")
                    appendLine("quotaStatus=${diag.quotaSummaryStatus}, genMetaStatus=${diag.genMetaStatus}")
                    appendLine("autoCompact=enabled:$autoCompactEnabled, thresh:$autoCompactThreshold, status:$lastAutoCompactStatus, liveCtx:${active != null && active.conversationId in liveContextConvIds}, lockedConvs:${autoCompactLedger.size}, activeLocked:$activeLocked")
                    appendLine("autoReload=$autoReloadDiag")
                    appendLine("startup=$startupDiag, hostPicker=$hostPickerDiag, savedRemote:${AntigravityConfig.isRemoteInstanceUrl(prefs.getLastVisitedUrl())}, ready:$remoteSessionReady, mask:$showReconnectingMask, cleanRtc:$cleanWebRtcMode")
                    appendLine("docStart=$docStartDiag")
                    appendLine("zhCnDiag=$latestZhCnDiag")
                    appendLine("url=$currentUrl")
                    if (usageState.quotaBuckets.isNotEmpty()) {
                        val bList = usageState.quotaBuckets.take(8).joinToString(", ") { b ->
                            val pct = kotlin.math.round(kotlin.math.min(1.0, kotlin.math.max(0.0, b.remainingFraction)) * 100.0).toInt()
                            val cd = UsageStatsFormatter.formatCountdown(b.resetAtEpochMs, nowMs)
                            val winTag = if (cd.isNotEmpty()) "${b.windowKind}/$cd" else b.windowKind
                            "$winTag:${b.bucketId.take(24)}=$pct%@${b.source}"
                        }
                        appendLine("buckets=[$bList]")
                    }
                    if (active != null) {
                        appendLine("activeDetail=ctx:${active.estimatedContextTokens}/${active.maxContextTokens}, src:${active.contextSource}, in:${active.inputTokens}, cr:${active.cacheReadTokens}, out:${active.outputTokens}, calls:${active.generationCount}")
                    }
                    appendLine("lastRpc=${diag.lastRpcPath}")
                    appendLine("lastCT=${diag.lastContentType}")
                    appendLine("lastErr=${diag.lastError}")
                    appendLine("rpcHits=${diag.rpcHits}")
                }
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Usage Diagnostics", summary))
                Toast.makeText(context, "已复制用量诊断信息", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

private fun openInBrowser(context: Context, url: String) {
    try {
        val customTabsIntent = CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
        customTabsIntent.launchUrl(context, Uri.parse(url))
    } catch (_: Exception) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(context, "无法打开系统浏览器", Toast.LENGTH_SHORT).show()
        }
    }
}

private fun openBatteryOptimizationSettings(context: Context) {
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    if (pm?.isIgnoringBatteryOptimizations(context.packageName) == true) {
        Toast.makeText(context, "当前已设为电池无限制运行", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        val intent = Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${context.packageName}")
        )
        context.startActivity(intent)
    } catch (_: Exception) {
        try {
            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        } catch (_: Exception) {
            Toast.makeText(context, "请到系统电池设置中允许本应用后台无限制运行", Toast.LENGTH_LONG).show()
        }
    }
}

private fun saveBase64ToDownloads(
    context: Context,
    dataUrl: String,
    rawFileName: String,
    rawMimeType: String,
    onFinished: ((Boolean) -> Unit)? = null
) {
    val appCtx = context.applicationContext
    val mainExecutor = ContextCompat.getMainExecutor(appCtx)
    Thread {
        var succeeded = false
        try {
            val commaIdx = dataUrl.indexOf(',')
            val header = if (commaIdx > 0) dataUrl.substring(0, commaIdx) else ""
            val payload = if (commaIdx > 0) dataUrl.substring(commaIdx + 1) else dataUrl

            val headerMime = if (header.startsWith("data:", ignoreCase = true)) {
                header.removePrefix("data:").substringBefore(';').trim()
            } else {
                ""
            }
            val initialMime = when {
                headerMime.isNotBlank() && headerMime != "application/octet-stream" -> headerMime
                rawMimeType.isNotBlank() -> rawMimeType
                else -> "application/octet-stream"
            }

            val bytes = if (header.contains(";base64", ignoreCase = true) || commaIdx < 0) {
                Base64.decode(payload, Base64.DEFAULT)
            } else {
                Uri.decode(payload).toByteArray(Charsets.UTF_8)
            }

            val isApkContent = DownloadFileNameResolver.isApkZipBytes(bytes)
            var apkAppLabel: String? = null
            var apkVersionName: String? = null
            if (isApkContent && DownloadFileNameResolver.isRandomOrGenericName(rawFileName)) {
                val probeFile = File(appCtx.cacheDir, "apk_probe_${System.currentTimeMillis()}.apk")
                try {
                    FileOutputStream(probeFile).use { it.write(bytes) }
                    val pm = appCtx.packageManager
                    val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageArchiveInfo(
                            probeFile.absolutePath,
                            PackageManager.PackageInfoFlags.of(0L)
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageArchiveInfo(probeFile.absolutePath, 0)
                    }
                    if (pkgInfo != null) {
                        apkVersionName = pkgInfo.versionName
                        val appInfo = pkgInfo.applicationInfo
                        if (appInfo != null) {
                            appInfo.sourceDir = probeFile.absolutePath
                            appInfo.publicSourceDir = probeFile.absolutePath
                            apkAppLabel = runCatching { pm.getApplicationLabel(appInfo).toString() }
                                .getOrNull()
                                ?.takeIf { it.isNotBlank() }
                        }
                        if (apkAppLabel.isNullOrBlank()) {
                            apkAppLabel = pkgInfo.packageName?.substringAfterLast('.')
                        }
                    }
                } catch (_: Exception) {
                } finally {
                    runCatching { probeFile.delete() }
                }
            }

            val fallbackExt = MimeTypeMap.getSingleton().getExtensionFromMimeType(initialMime)
            var (cleanName, mimeType) = DownloadFileNameResolver.resolveFileNameAndMime(
                rawName = rawFileName,
                contentDisposition = null,
                url = null,
                rawMime = initialMime,
                isApkContent = isApkContent,
                apkAppLabel = apkAppLabel,
                apkVersionName = apkVersionName,
                fallbackExtension = fallbackExt
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = appCtx.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, cleanName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("MediaStore Downloads insert failed")
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(bytes)
                    } ?: throw IllegalStateException("Unable to open output stream")

                    val doneValues = ContentValues().apply {
                        put(MediaStore.Downloads.IS_PENDING, 0)
                    }
                    resolver.update(uri, doneValues, null, null)
                } catch (writeErr: Exception) {
                    runCatching { resolver.delete(uri, null, null) }
                    throw writeErr
                }
            } else {
                val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                dir.mkdirs()
                var file = File(dir, cleanName)
                if (file.exists()) {
                    val dotIdx = cleanName.lastIndexOf('.')
                    val uniqueName = if (dotIdx > 0) {
                        "${cleanName.substring(0, dotIdx)}_${System.currentTimeMillis()}.${cleanName.substring(dotIdx + 1)}"
                    } else {
                        "${cleanName}_${System.currentTimeMillis()}"
                    }
                    file = File(dir, uniqueName)
                }
                FileOutputStream(file).use { it.write(bytes) }
                cleanName = file.name
            }

            succeeded = true
            mainExecutor.execute {
                Toast.makeText(appCtx, "已保存到下载目录：$cleanName", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            mainExecutor.execute {
                Toast.makeText(appCtx, "下载失败：${e.message ?: "未知错误"}", Toast.LENGTH_LONG).show()
            }
        } finally {
            onFinished?.invoke(succeeded)
        }
    }.apply {
        isDaemon = true
        start()
    }
}
