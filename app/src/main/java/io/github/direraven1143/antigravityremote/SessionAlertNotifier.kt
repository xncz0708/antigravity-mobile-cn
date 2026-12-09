package io.github.direraven1143.antigravityremote

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/**
 * Emits high-priority local notifications + gentle haptic vibration when the app is
 * backgrounded and the remote session requires approval or finishes generating a response.
 */
object SessionAlertNotifier {
    private const val CHANNEL_ID = "antigravity_session_alerts"
    private const val CHANNEL_NAME = "会话审批与完成提醒"
    private const val NOTIFICATION_ID_APPROVAL = 2041
    private const val NOTIFICATION_ID_COMPLETED = 2042
    internal const val ALERT_COOLDOWN_MS = 8_000L

    @Volatile
    private var lastApprovalAlertMs: Long = 0L

    @Volatile
    private var lastCompletedAlertMs: Long = 0L

    internal fun shouldEmitAlert(
        eventType: String,
        alertsEnabled: Boolean,
        isAppInForeground: Boolean,
        lastSentAtMs: Long,
        nowMs: Long
    ): Boolean {
        if (!alertsEnabled || isAppInForeground) return false
        if (eventType != "approval" && eventType != "completed") return false
        return lastSentAtMs <= 0L || (nowMs - lastSentAtMs) >= ALERT_COOLDOWN_MS
    }

    fun notifyEvent(
        context: Context,
        eventType: String,
        rawMessage: String,
        isAppInForeground: Boolean,
        alertsEnabled: Boolean
    ) {
        val normalizedType = eventType.trim().lowercase()
        val nowMs = System.currentTimeMillis()
        val lastSent = when (normalizedType) {
            "approval" -> lastApprovalAlertMs
            "completed" -> lastCompletedAlertMs
            else -> return
        }
        if (!shouldEmitAlert(normalizedType, alertsEnabled, isAppInForeground, lastSent, nowMs)) {
            return
        }

        if (normalizedType == "approval") {
            lastApprovalAlertMs = nowMs
        } else {
            lastCompletedAlertMs = nowMs
        }

        val appCtx = context.applicationContext
        vibrateOnce(appCtx, isUrgent = normalizedType == "approval")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appCtx,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val manager = appCtx.getSystemService(NotificationManager::class.java) ?: return
        ensureChannel(manager)

        val openIntent = Intent(appCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appCtx,
            if (normalizedType == "approval") 11 else 12,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = if (normalizedType == "approval") {
            "Antigravity 等待你审批"
        } else {
            "Antigravity 任务已完成"
        }
        val body = rawMessage.trim().ifEmpty {
            if (normalizedType == "approval") {
                "检测到远程任务请求权限审批，点击返回确认。"
            } else {
                "AI 已完成本轮回复，点击返回查看结果。"
            }
        }

        val notification = NotificationCompat.Builder(appCtx, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val id = if (normalizedType == "approval") NOTIFICATION_ID_APPROVAL else NOTIFICATION_ID_COMPLETED
        runCatching { manager.notify(id, notification) }
    }

    private fun ensureChannel(manager: NotificationManager) {
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "切到后台时提醒 AI 审批请求与回复完成"
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    private fun vibrateOnce(context: Context, isUrgent: Boolean) {
        try {
            val durationMs = if (isUrgent) 220L else 120L
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(VibratorManager::class.java)
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            }
        } catch (_: Exception) {
        }
    }
}
