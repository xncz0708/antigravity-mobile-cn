package io.github.direraven1143.antigravityremote

import java.io.File
import java.util.Locale

object CacheMaintenance {
    const val DEFAULT_TEMP_FILE_MAX_AGE_MS: Long = 24L * 60L * 60L * 1000L

    fun shouldAutoCleanOnStartup(
        lastVersionCode: Long,
        currentVersionCode: Long
    ): Boolean {
        return currentVersionCode > 0L && lastVersionCode != currentVersionCode
    }

    fun computeDirectorySizeBytes(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length().coerceAtLeast(0L)
        var total = 0L
        val children = dir.listFiles() ?: return 0L
        for (child in children) {
            total += if (child.isDirectory) {
                computeDirectorySizeBytes(child)
            } else {
                child.length().coerceAtLeast(0L)
            }
        }
        return total
    }

    fun clearDirectoryContents(dir: File?): Long {
        if (dir == null || !dir.exists() || !dir.isDirectory) return 0L
        var freed = 0L
        val children = dir.listFiles() ?: return 0L
        for (child in children) {
            freed += deleteRecursivelyCountingBytes(child)
        }
        return freed
    }

    private val SAFE_WEBVIEW_PROFILE_CACHE_SUBDIRS = listOf(
        "Cache",
        "Code Cache",
        "GPUCache",
        "DawnGraphiteCache",
        "DawnWebGPUCache",
        "Shared Dictionary",
        "Service Worker/CacheStorage",
        "Service Worker/ScriptCache"
    )

    fun clearWebViewProfileCaches(dataDir: File?): Long {
        if (dataDir == null || !dataDir.exists() || !dataDir.isDirectory) return 0L
        val webViewRoot = File(dataDir, "app_webview")
        if (!webViewRoot.exists() || !webViewRoot.isDirectory) return 0L
        var freed = 0L
        val profileDirs = listOf(File(webViewRoot, "Default"), webViewRoot)
        for (profileDir in profileDirs) {
            if (!profileDir.exists() || !profileDir.isDirectory) continue
            for (rel in SAFE_WEBVIEW_PROFILE_CACHE_SUBDIRS) {
                val target = File(profileDir, rel)
                if (target.exists() && target.isDirectory) {
                    freed += clearDirectoryContents(target)
                }
            }
        }
        return freed
    }

    fun clearNonWebViewCacheContents(cacheDir: File?): Long {
        if (cacheDir == null || !cacheDir.exists() || !cacheDir.isDirectory) return 0L
        var freed = 0L
        val children = cacheDir.listFiles() ?: return 0L
        for (child in children) {
            if (child.name.equals("WebView", ignoreCase = true)) continue
            freed += deleteRecursivelyCountingBytes(child)
        }
        return freed
    }

    fun pruneTempFiles(
        cacheDir: File?,
        maxAgeMs: Long = DEFAULT_TEMP_FILE_MAX_AGE_MS,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        if (cacheDir == null || !cacheDir.exists() || !cacheDir.isDirectory) return 0
        var deleted = 0
        val children = cacheDir.listFiles() ?: return 0
        for (child in children) {
            if (!child.isFile) continue
            val name = child.name
            val isManagedTemp =
                (name.startsWith("agy_capture_") && name.endsWith(".jpg")) ||
                    (name.startsWith("apk_probe_") && name.endsWith(".apk"))
            if (isManagedTemp && (nowMs - child.lastModified() >= maxAgeMs)) {
                if (runCatching { child.delete() }.getOrDefault(false)) {
                    deleted++
                }
            }
        }
        deleted += ImageUploadOptimizer.cleanupExpiredFilesInDir(
            File(cacheDir, ImageUploadOptimizer.CACHE_SUBDIR),
            nowMs = nowMs
        )
        deleted += AppUpdater.cleanupOtaCacheDir(
            otaDir = File(cacheDir, AppUpdater.OTA_CACHE_SUBDIR),
            maxAgeMs = AppUpdater.OTA_FILE_MAX_AGE_MS,
            nowMs = nowMs
        )
        return deleted
    }

    fun formatCacheSize(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
            safe >= 1024L -> String.format(Locale.US, "%d KB", safe / 1024L)
            else -> "$safe B"
        }
    }

    private fun deleteRecursivelyCountingBytes(target: File): Long {
        if (!target.exists()) return 0L
        if (target.isDirectory) {
            var freed = 0L
            val children = target.listFiles()
            if (children != null) {
                for (child in children) {
                    freed += deleteRecursivelyCountingBytes(child)
                }
            }
            runCatching { target.delete() }
            return freed
        }
        val size = target.length().coerceAtLeast(0L)
        return if (runCatching { target.delete() }.getOrDefault(false)) size else 0L
    }
}
