package io.github.direraven1143.antigravityremote

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

data class AppVersionInfo(
    val versionCode: Long,
    val versionName: String
)

data class UpdateReleaseInfo(
    val versionCode: Long,
    val versionName: String,
    val sha256: String?,
    val apkUrl: String,
    val releasePageUrl: String,
    val notes: String,
    val sizeBytes: Long = 0L
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(val release: UpdateReleaseInfo) : UpdateCheckResult()
    data class UpToDate(val latestVersionName: String, val latestVersionCode: Long) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

sealed class OtaDownloadResult {
    data class ReadyToInstall(val apkFile: File, val sha256: String) : OtaDownloadResult()
    data class Error(val message: String) : OtaDownloadResult()
}

object AppUpdater {
    const val REPO_OWNER = "xncz0708"
    const val REPO_NAME = "antigravity-mobile-cn"
    const val RELEASES_PAGE_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases"
    const val LATEST_MANIFEST_URL =
        "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest/download/version.json"
    const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"

    const val OTA_CACHE_SUBDIR = "ota_updates"
    const val AUTO_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L
    const val OTA_FILE_MAX_AGE_MS = 24L * 60L * 60L * 1000L

    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val MAX_REDIRECTS = 5
    private const val MAX_JSON_BYTES = 512 * 1024
    private const val MAX_APK_BYTES = 150L * 1024L * 1024L

    fun getInstalledVersion(context: Context): AppVersionInfo {
        return try {
            val pm = context.packageManager
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }
            val name = pkgInfo.versionName?.trim().orEmpty().ifEmpty { "1.0.0" }
            AppVersionInfo(versionCode = code, versionName = name)
        } catch (_: Exception) {
            AppVersionInfo(versionCode = 0L, versionName = "1.0.0")
        }
    }

    fun isAllowedUpdateUrl(url: String?): Boolean {
        val raw = url?.trim().orEmpty()
        if (raw.isEmpty()) return false
        val uri = runCatching { URI(raw) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
        if (scheme != "https") return false
        val host = uri.host?.lowercase(Locale.US)?.trimEnd('.') ?: return false
        if (host.isEmpty()) return false
        return host == "github.com" ||
            host == "api.github.com" ||
            host.endsWith(".github.com") ||
            host.endsWith(".githubusercontent.com")
    }

    fun normalizeSha256(raw: String?): String? {
        val cleaned = raw
            ?.trim()
            ?.removePrefix("sha256:")
            ?.removePrefix("SHA256:")
            ?.trim()
            ?.lowercase(Locale.US)
            .orEmpty()
        if (cleaned.length != 64) return null
        return if (cleaned.all { it in '0'..'9' || it in 'a'..'f' }) cleaned else null
    }

    fun isNewerVersion(
        remoteVersionCode: Long,
        remoteVersionName: String,
        currentVersionCode: Long,
        currentVersionName: String
    ): Boolean {
        if (remoteVersionCode > 0L && currentVersionCode > 0L) {
            return remoteVersionCode > currentVersionCode
        }
        val remoteParts = parseNumericVersionParts(remoteVersionName)
        val currentParts = parseNumericVersionParts(currentVersionName)
        val count = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until count) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    internal fun parseNumericVersionParts(versionName: String): List<Int> {
        val cleaned = versionName
            .trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        if (cleaned.isEmpty()) return emptyList()
        return cleaned.split('.').mapNotNull { part ->
            part.trim().toIntOrNull()
        }
    }

    fun parseVersionManifestJson(json: String): UpdateReleaseInfo? {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return null
        val versionCode = root.optLong("versionCode", -1L)
        val versionName = root.optString("versionName", "").trim()
        val apkUrl = root.optString("apkUrl", "").trim()
        if (versionCode <= 0L || versionName.isEmpty() || !isAllowedUpdateUrl(apkUrl)) {
            return null
        }
        val sha256 = normalizeSha256(root.optString("sha256", ""))
        val releasePageUrl = root.optString("releasePageUrl", "").trim()
            .takeIf { isAllowedUpdateUrl(it) }
            ?: RELEASES_PAGE_URL
        val notes = root.optString("notes", "").trim()
        val sizeBytes = root.optLong("sizeBytes", 0L).coerceAtLeast(0L)
        return UpdateReleaseInfo(
            versionCode = versionCode,
            versionName = versionName,
            sha256 = sha256,
            apkUrl = apkUrl,
            releasePageUrl = releasePageUrl,
            notes = notes,
            sizeBytes = sizeBytes
        )
    }

    fun parseGitHubReleaseApiJson(json: String): Pair<UpdateReleaseInfo?, String?> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return null to null
        val tagName = root.optString("tag_name", "").trim()
        val releasePageUrl = root.optString("html_url", "").trim()
            .takeIf { isAllowedUpdateUrl(it) }
            ?: RELEASES_PAGE_URL
        val body = root.optString("body", "").trim()
        val assets = root.optJSONArray("assets") ?: return null to null

        var manifestUrl: String? = null
        var apkUrl: String? = null
        var apkDigest: String? = null
        var apkSize = 0L

        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "").trim()
            val dlUrl = asset.optString("browser_download_url", "").trim()
            if (!isAllowedUpdateUrl(dlUrl)) continue
            if (name.equals("version.json", ignoreCase = true)) {
                manifestUrl = dlUrl
            } else if (name.endsWith(".apk", ignoreCase = true)) {
                if (apkUrl == null || name.contains("release", ignoreCase = true)) {
                    apkUrl = dlUrl
                    apkDigest = normalizeSha256(asset.optString("digest", ""))
                    apkSize = asset.optLong("size", 0L).coerceAtLeast(0L)
                }
            }
        }

        val fallbackInfo = if (apkUrl != null && tagName.isNotEmpty()) {
            val normalizedName = tagName.removePrefix("v").removePrefix("V")
            UpdateReleaseInfo(
                versionCode = 0L,
                versionName = normalizedName,
                sha256 = apkDigest,
                apkUrl = apkUrl,
                releasePageUrl = releasePageUrl,
                notes = body,
                sizeBytes = apkSize
            )
        } else {
            null
        }
        return fallbackInfo to manifestUrl
    }

    fun checkForUpdate(installed: AppVersionInfo): UpdateCheckResult {
        val manifestResult = runCatching {
            fetchTextFromAllowedUrl(LATEST_MANIFEST_URL)
        }
        if (manifestResult.isSuccess) {
            val parsed = parseVersionManifestJson(manifestResult.getOrThrow())
            if (parsed != null) {
                return evaluateAgainstInstalled(parsed, installed)
            }
        }

        // Fallback to GitHub Releases REST API (public repo allows unauthenticated GET)
        val apiResult = runCatching {
            fetchTextFromAllowedUrl(LATEST_RELEASE_API_URL, acceptHeader = "application/vnd.github+json")
        }
        if (apiResult.isFailure) {
            val err = apiResult.exceptionOrNull()?.message ?: manifestResult.exceptionOrNull()?.message
            return UpdateCheckResult.Error("检查更新失败：${err ?: "无法连接 GitHub"}")
        }
        val (fallbackInfo, manifestAssetUrl) = parseGitHubReleaseApiJson(apiResult.getOrThrow())
        if (manifestAssetUrl != null) {
            val assetManifest = runCatching { fetchTextFromAllowedUrl(manifestAssetUrl) }.getOrNull()
                ?.let { parseVersionManifestJson(it) }
            if (assetManifest != null) {
                return evaluateAgainstInstalled(assetManifest, installed)
            }
        }
        if (fallbackInfo != null) {
            return evaluateAgainstInstalled(fallbackInfo, installed)
        }
        return UpdateCheckResult.Error("仓库暂无可用 Release 安装包，请稍后重试或查看 GitHub Actions")
    }

    internal fun evaluateAgainstInstalled(
        remote: UpdateReleaseInfo,
        installed: AppVersionInfo
    ): UpdateCheckResult {
        return if (
            isNewerVersion(
                remoteVersionCode = remote.versionCode,
                remoteVersionName = remote.versionName,
                currentVersionCode = installed.versionCode,
                currentVersionName = installed.versionName
            )
        ) {
            UpdateCheckResult.UpdateAvailable(remote)
        } else {
            UpdateCheckResult.UpToDate(
                latestVersionName = remote.versionName,
                latestVersionCode = remote.versionCode
            )
        }
    }

    fun downloadAndVerifyApk(
        context: Context,
        release: UpdateReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): OtaDownloadResult {
        val expectedSha = normalizeSha256(release.sha256)
            ?: return OtaDownloadResult.Error("该版本缺少 SHA-256 校验摘要，为确保安全请前往 GitHub Release 手动下载")

        if (!isAllowedUpdateUrl(release.apkUrl)) {
            return OtaDownloadResult.Error("更新下载地址未通过 HTTPS / GitHub 域名安全校验")
        }

        val otaDir = File(context.cacheDir, OTA_CACHE_SUBDIR).apply { mkdirs() }
        val safeTag = release.versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val targetFile = File(otaDir, "Antigravity-CN-${release.versionCode}-$safeTag.apk")
        val partFile = File(otaDir, "${targetFile.name}.part")

        cleanupOtaCacheDir(otaDir, keepFileName = targetFile.name, maxAgeMs = OTA_FILE_MAX_AGE_MS)

        if (targetFile.exists() && targetFile.isFile && targetFile.length() > 0L) {
            val existingHash = computeSha256Hex(targetFile)
            if (existingHash == expectedSha) {
                val len = targetFile.length()
                onProgress(len, len)
                return OtaDownloadResult.ReadyToInstall(targetFile, existingHash)
            }
            runCatching { targetFile.delete() }
        }

        var conn: HttpURLConnection? = null
        try {
            conn = openAllowedConnection(release.apkUrl, acceptHeader = "application/vnd.android.package-archive,application/octet-stream,*/*")
            val status = conn.responseCode
            if (status !in 200..299) {
                return OtaDownloadResult.Error("下载失败（HTTP $status）")
            }
            val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: release.sizeBytes
            if (totalBytes > MAX_APK_BYTES) {
                return OtaDownloadResult.Error("安装包体积异常，已中止下载")
            }

            runCatching { partFile.delete() }
            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            BufferedInputStream(conn.inputStream, 32 * 1024).use { input ->
                FileOutputStream(partFile).use { output ->
                    val buf = ByteArray(32 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read < 0) break
                        if (read == 0) continue
                        downloaded += read
                        if (downloaded > MAX_APK_BYTES) {
                            throw IllegalStateException("安装包体积超过安全上限")
                        }
                        digest.update(buf, 0, read)
                        output.write(buf, 0, read)
                        onProgress(downloaded, totalBytes)
                    }
                    output.fd.sync()
                }
            }

            val actualSha = digest.digest().joinToString("") { "%02x".format(Locale.US, it) }
            if (actualSha != expectedSha) {
                runCatching { partFile.delete() }
                return OtaDownloadResult.Error("安装包完整性校验失败（SHA-256 不匹配），已自动清理")
            }

            runCatching { targetFile.delete() }
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                runCatching { partFile.delete() }
            }
            return OtaDownloadResult.ReadyToInstall(targetFile, actualSha)
        } catch (e: Exception) {
            runCatching { partFile.delete() }
            return OtaDownloadResult.Error("下载更新失败：${e.message ?: "网络异常"}")
        } finally {
            conn?.disconnect()
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun buildUnknownSourcesSettingsIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildInstallApkIntent(context: Context, apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun computeSha256Hex(file: File): String? {
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { input ->
                val buf = ByteArray(32 * 1024)
                while (true) {
                    val read = input.read(buf)
                    if (read < 0) break
                    if (read > 0) digest.update(buf, 0, read)
                }
            }
            digest.digest().joinToString("") { "%02x".format(Locale.US, it) }
        }.getOrNull()
    }

    fun cleanupOtaCacheDir(
        otaDir: File?,
        keepFileName: String? = null,
        maxAgeMs: Long = OTA_FILE_MAX_AGE_MS,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        if (otaDir == null || !otaDir.exists() || !otaDir.isDirectory) return 0
        var deleted = 0
        val children = otaDir.listFiles() ?: return 0
        for (child in children) {
            if (!child.isFile) continue
            val isStalePart = child.name.endsWith(".part")
            val isOtherExpired = child.name != keepFileName && (nowMs - child.lastModified() >= maxAgeMs)
            if (isStalePart || isOtherExpired) {
                if (runCatching { child.delete() }.getOrDefault(false)) {
                    deleted++
                }
            }
        }
        return deleted
    }

    private fun fetchTextFromAllowedUrl(
        url: String,
        acceptHeader: String = "application/json,text/plain,*/*"
    ): String {
        val conn = openAllowedConnection(url, acceptHeader = acceptHeader)
        try {
            val status = conn.responseCode
            if (status !in 200..299) {
                throw IllegalStateException("HTTP $status")
            }
            val bytes = BufferedInputStream(conn.inputStream).use { input ->
                val buffer = ByteArray(16 * 1024)
                var total = 0
                val out = java.io.ByteArrayOutputStream()
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > MAX_JSON_BYTES) {
                        throw IllegalStateException("响应体积过大")
                    }
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            }
            return bytes.toString(Charsets.UTF_8.name())
        } finally {
            conn.disconnect()
        }
    }

    private fun openAllowedConnection(
        initialUrl: String,
        acceptHeader: String
    ): HttpURLConnection {
        var currentUrl = initialUrl
        for (hop in 0..MAX_REDIRECTS) {
            if (!isAllowedUpdateUrl(currentUrl)) {
                throw SecurityException("拦截不受信任的重定向目标")
            }
            val parsedUrl = URL(currentUrl)
            val conn = (parsedUrl.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("Accept", acceptHeader)
                setRequestProperty("User-Agent", "Antigravity-Mobile-CN-Updater")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")?.trim().orEmpty()
                conn.disconnect()
                if (location.isEmpty()) {
                    throw IllegalStateException("重定向缺少目标地址")
                }
                currentUrl = URI(currentUrl).resolve(location).toString()
                continue
            }
            return conn
        }
        throw IllegalStateException("重定向次数过多")
    }
}
