package io.github.direraven1143.antigravityremote

import java.io.ByteArrayInputStream
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipInputStream

/**
 * Pure Kotlin helper for resolving clean download filenames and MIME types,
 * including RFC 5987 Content-Disposition, signed URL query parameters, and
 * APK ZIP header inspection for blob/octet-stream downloads.
 */
object DownloadFileNameResolver {
    const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    private const val OCTET_STREAM = "application/octet-stream"

    private val UUID_STEM_REGEX = Regex(
        "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
    )
    private val RANDOM_HEX_REGEX = Regex("^[0-9a-fA-F]{16,}$")
    private val LONG_OPAQUE_TOKEN_REGEX = Regex("^[A-Za-z0-9_-]{24,}$")
    private val RFC5987_FILENAME_REGEX = Regex(
        """filename\*\s*=\s*(?:[A-Za-z0-9_-]+'[A-Za-z0-9_-]*')?([^;\r\n]+)""",
        RegexOption.IGNORE_CASE
    )
    private val QUOTED_FILENAME_REGEX = Regex(
        """filename\s*=\s*"([^"\r\n]+)"""",
        RegexOption.IGNORE_CASE
    )
    private val UNQUOTED_FILENAME_REGEX = Regex(
        """filename\s*=\s*([^;\s"\r\n]+)""",
        RegexOption.IGNORE_CASE
    )
    private val GENERIC_STEMS = setOf(
        "download", "downloadfile", "file", "blob", "untitled", "attachment", "bin"
    )
    private val UNSAFE_FILENAME_CHARS_REGEX = Regex("[\\\\:*?\"<>|\\r\\n\\t]")
    private val NON_FRIENDLY_TOKEN_REGEX = Regex("[^A-Za-z0-9._-]+")

    fun sanitizeFileName(raw: String): String {
        return raw
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .substringBefore('?')
            .substringBefore('#')
            .replace(UNSAFE_FILENAME_CHARS_REGEX, "_")
            .trim()
            .trim('.')
    }

    fun parseContentDispositionFileName(contentDisposition: String?): String? {
        if (contentDisposition.isNullOrBlank()) return null

        val rfc5987 = RFC5987_FILENAME_REGEX.find(contentDisposition)?.groupValues?.get(1)?.trim()
        if (!rfc5987.isNullOrBlank()) {
            val decoded = safeUrlDecode(rfc5987.trim('"'))
            val clean = sanitizeFileName(decoded)
            if (clean.isNotBlank()) return clean
        }

        val quoted = QUOTED_FILENAME_REGEX.find(contentDisposition)?.groupValues?.get(1)
        if (!quoted.isNullOrBlank()) {
            val clean = sanitizeFileName(safeUrlDecode(quoted))
            if (clean.isNotBlank()) return clean
        }

        val unquoted = UNQUOTED_FILENAME_REGEX.find(contentDisposition)?.groupValues?.get(1)
        if (!unquoted.isNullOrBlank()) {
            val clean = sanitizeFileName(safeUrlDecode(unquoted))
            if (clean.isNotBlank()) return clean
        }
        return null
    }

    fun extractFileNameFromUrl(url: String?): String? {
        if (url.isNullOrBlank()) return null
        val trimmed = url.trim()
        if (trimmed.startsWith("blob:", ignoreCase = true) ||
            trimmed.startsWith("data:", ignoreCase = true)
        ) {
            return null
        }

        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            null
        } ?: return null

        val rawQuery = uri.rawQuery
        if (!rawQuery.isNullOrBlank()) {
            val params = rawQuery.split('&').mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null
                else pair.substring(0, idx).lowercase(Locale.US) to safeUrlDecode(pair.substring(idx + 1))
            }

            for ((key, value) in params) {
                if (key == "response-content-disposition" || key == "content-disposition") {
                    val fromCd = parseContentDispositionFileName(value)
                    if (!fromCd.isNullOrBlank()) return fromCd
                }
            }
            for ((key, value) in params) {
                if (key == "filename" || key == "file" || key == "name" || key == "download") {
                    val clean = sanitizeFileName(value)
                    if (clean.isNotBlank() && clean.contains('.')) return clean
                }
            }
        }

        val rawPath = uri.rawPath ?: return null
        val lastSeg = rawPath.substringAfterLast('/')
        if (lastSeg.isNotBlank()) {
            val clean = sanitizeFileName(safeUrlDecode(lastSeg))
            if (clean.isNotBlank() && clean.contains('.') && !isRandomOrGenericName(clean)) {
                return clean
            }
        }
        return null
    }

    fun isRandomOrGenericName(name: String?): Boolean {
        if (name.isNullOrBlank()) return true
        val clean = sanitizeFileName(name)
        if (clean.isBlank()) return true

        val dotIdx = clean.lastIndexOf('.')
        val stem = if (dotIdx > 0) clean.substring(0, dotIdx) else clean
        val lowerStem = stem.lowercase(Locale.US)

        if (lowerStem in GENERIC_STEMS) return true
        if (UUID_STEM_REGEX.matches(stem)) return true
        if (RANDOM_HEX_REGEX.matches(stem)) return true
        if (LONG_OPAQUE_TOKEN_REGEX.matches(stem)) {
            val hasSeparators = stem.contains('-') || stem.contains('_')
            val digitCount = stem.count { it.isDigit() }
            if (!hasSeparators || digitCount >= 6) {
                return true
            }
        }
        return false
    }

    fun isApkZipBytes(bytes: ByteArray): Boolean {
        if (bytes.size < 30) return false
        if (bytes[0] != 0x50.toByte() || bytes[1] != 0x4B.toByte() ||
            bytes[2] != 0x03.toByte() || bytes[3] != 0x04.toByte()
        ) {
            return false
        }
        return try {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                var inspected = 0
                while (inspected < 512) {
                    val entry = zis.nextEntry ?: break
                    inspected++
                    if (entry.name == "AndroidManifest.xml") {
                        return true
                    }
                }
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun resolveFileNameAndMime(
        rawName: String,
        contentDisposition: String?,
        url: String?,
        rawMime: String,
        isApkContent: Boolean,
        apkAppLabel: String? = null,
        apkVersionName: String? = null,
        fallbackExtension: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<String, String> {
        val fromCd = parseContentDispositionFileName(contentDisposition)
        val fromUrl = extractFileNameFromUrl(url)
        val cleanRaw = sanitizeFileName(rawName)

        var chosen = when {
            !fromCd.isNullOrBlank() && !isRandomOrGenericName(fromCd) -> fromCd
            cleanRaw.isNotBlank() && !isRandomOrGenericName(cleanRaw) -> cleanRaw
            !fromUrl.isNullOrBlank() && !isRandomOrGenericName(fromUrl) -> fromUrl
            !fromCd.isNullOrBlank() -> fromCd
            !fromUrl.isNullOrBlank() -> fromUrl
            cleanRaw.isNotBlank() -> cleanRaw
            else -> "download"
        }

        val normalizedRawMime = rawMime.trim().lowercase(Locale.US)
        val looksLikeApk = isApkContent ||
            normalizedRawMime == APK_MIME_TYPE ||
            chosen.endsWith(".apk", ignoreCase = true) ||
            chosen.endsWith(".apk.bin", ignoreCase = true)

        if (looksLikeApk) {
            chosen = when {
                chosen.endsWith(".apk.bin", ignoreCase = true) -> chosen.dropLast(4)
                chosen.endsWith(".bin", ignoreCase = true) -> chosen.dropLast(4) + ".apk"
                chosen.endsWith(".zip", ignoreCase = true) -> chosen.dropLast(4) + ".apk"
                chosen.endsWith(".apk", ignoreCase = true) -> chosen
                else -> "$chosen.apk"
            }

            if (isRandomOrGenericName(chosen)) {
                chosen = buildFriendlyApkName(apkAppLabel, apkVersionName, nowMs)
            }
            return chosen to APK_MIME_TYPE
        }

        val resolvedMime = normalizedRawMime.ifBlank { OCTET_STREAM }

        if (!chosen.contains('.') && !fallbackExtension.isNullOrBlank()) {
            chosen = "$chosen.${fallbackExtension.trimStart('.')}"
        }
        return chosen to resolvedMime
    }

    private fun buildFriendlyApkName(
        apkAppLabel: String?,
        apkVersionName: String?,
        nowMs: Long
    ): String {
        val cleanLabel = (apkAppLabel ?: "")
            .trim()
            .replace(NON_FRIENDLY_TOKEN_REGEX, "-")
            .trim('-', '.', '_')
        val cleanVer = (apkVersionName ?: "")
            .trim()
            .replace(NON_FRIENDLY_TOKEN_REGEX, "-")
            .trim('-', '.', '_')

        return when {
            cleanLabel.isNotBlank() && cleanVer.isNotBlank() -> {
                val verPrefix = if (cleanVer.startsWith("v", ignoreCase = true)) cleanVer else "v$cleanVer"
                "$cleanLabel-$verPrefix.apk"
            }
            cleanLabel.isNotBlank() -> "$cleanLabel.apk"
            cleanVer.isNotBlank() -> {
                val verPrefix = if (cleanVer.startsWith("v", ignoreCase = true)) cleanVer else "v$cleanVer"
                "app-$verPrefix.apk"
            }
            else -> "app-$nowMs.apk"
        }
    }

    fun shouldSuppressSpuriousBlobError(
        nowMs: Long,
        lastHandledBlobAtMs: Long,
        lastSavedDownloadAtMs: Long,
        activeBlobTransfers: Int = 0,
        windowMs: Long = 30_000L
    ): Boolean {
        if (activeBlobTransfers > 0) {
            return true
        }
        if (lastHandledBlobAtMs > 0L && (nowMs - lastHandledBlobAtMs) in 0L..windowMs) {
            return true
        }
        if (lastSavedDownloadAtMs > 0L && (nowMs - lastSavedDownloadAtMs) in 0L..windowMs) {
            return true
        }
        return false
    }

    private fun safeUrlDecode(value: String): String {
        return try {
            URLDecoder.decode(value, StandardCharsets.UTF_8.name())
        } catch (_: Exception) {
            value
        }
    }
}
