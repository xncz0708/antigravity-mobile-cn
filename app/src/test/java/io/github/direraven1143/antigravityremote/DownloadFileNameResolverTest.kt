package io.github.direraven1143.antigravityremote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class DownloadFileNameResolverTest {

    private fun buildZipBytes(vararg entryNames: String): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            for (name in entryNames) {
                zos.putNextEntry(ZipEntry(name))
                zos.write("test-content".toByteArray())
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    @Test
    fun parsesRfc5987AndQuotedContentDisposition() {
        assertEquals(
            "antigravity-v1.4.5.apk",
            DownloadFileNameResolver.parseContentDispositionFileName(
                "attachment; filename*=UTF-8''antigravity-v1.4.5.apk"
            )
        )
        assertEquals(
            "My App v2.apk",
            DownloadFileNameResolver.parseContentDispositionFileName(
                "attachment; filename=\"fallback.bin\"; filename*=UTF-8''My%20App%20v2.apk"
            )
        )
        assertEquals(
            "release.apk",
            DownloadFileNameResolver.parseContentDispositionFileName(
                "attachment; filename=\"release.apk\""
            )
        )
    }

    @Test
    fun extractsFileNameFromSignedUrlQueryParams() {
        val signedUrl = "https://objects.githubusercontent.com/github-production-release-asset-2e65be/123456789/9f8e7d6c-5b4a-4321-8765-abcdef123456" +
            "?response-content-disposition=attachment%3B%20filename%3Dantigravity-v1.4.5.apk" +
            "&response-content-type=application%2Foctet-stream"
        val (name, mime) = DownloadFileNameResolver.resolveFileNameAndMime(
            rawName = "9f8e7d6c-5b4a-4321-8765-abcdef123456.bin",
            contentDisposition = null,
            url = signedUrl,
            rawMime = "application/octet-stream",
            isApkContent = false
        )
        assertEquals("antigravity-v1.4.5.apk", name)
        assertEquals(DownloadFileNameResolver.APK_MIME_TYPE, mime)
    }

    @Test
    fun detectsApkZipBytesAccurately() {
        val apkBytes = buildZipBytes("META-INF/MANIFEST.MF", "AndroidManifest.xml", "classes.dex")
        val plainZipBytes = buildZipBytes("README.md", "notes.txt")
        val textBytes = "hello world not a zip".toByteArray()

        assertTrue(DownloadFileNameResolver.isApkZipBytes(apkBytes))
        assertFalse(DownloadFileNameResolver.isApkZipBytes(plainZipBytes))
        assertFalse(DownloadFileNameResolver.isApkZipBytes(textBytes))
    }

    @Test
    fun renamesRandomBinBlobToFriendlyApkUsingArchiveMetadata() {
        val (name, mime) = DownloadFileNameResolver.resolveFileNameAndMime(
            rawName = "3f8a9c2e-7b4d-41a2-9e1f-8c0d2a5b6e7f.bin",
            contentDisposition = null,
            url = "blob:https://antigravity.google.com/3f8a9c2e-7b4d-41a2-9e1f-8c0d2a5b6e7f",
            rawMime = "application/octet-stream",
            isApkContent = true,
            apkAppLabel = "Antigravity Remote",
            apkVersionName = "1.4.5"
        )
        assertEquals("Antigravity-Remote-v1.4.5.apk", name)
        assertEquals(DownloadFileNameResolver.APK_MIME_TYPE, mime)
    }

    @Test
    fun preservesMeaningfulNameAndFixesBinExtensionForApk() {
        val (name, mime) = DownloadFileNameResolver.resolveFileNameAndMime(
            rawName = "custom-kindle-v2.1.bin",
            contentDisposition = null,
            url = null,
            rawMime = "application/octet-stream",
            isApkContent = true,
            apkAppLabel = "Kindle",
            apkVersionName = "2.1"
        )
        assertEquals("custom-kindle-v2.1.apk", name)
        assertEquals(DownloadFileNameResolver.APK_MIME_TYPE, mime)
    }

    @Test
    fun suppressesSpuriousBlobFetchErrorWhenTransferActiveOrSucceeded() {
        assertTrue(
            DownloadFileNameResolver.shouldSuppressSpuriousBlobError(
                nowMs = 10_500L,
                lastHandledBlobAtMs = 10_000L,
                lastSavedDownloadAtMs = 0L,
                activeBlobTransfers = 0
            )
        )
        assertTrue(
            DownloadFileNameResolver.shouldSuppressSpuriousBlobError(
                nowMs = 32_000L,
                lastHandledBlobAtMs = 0L,
                lastSavedDownloadAtMs = 9_500L,
                activeBlobTransfers = 0
            )
        )
        assertTrue(
            DownloadFileNameResolver.shouldSuppressSpuriousBlobError(
                nowMs = 90_000L,
                lastHandledBlobAtMs = 0L,
                lastSavedDownloadAtMs = 0L,
                activeBlobTransfers = 1
            )
        )
        assertFalse(
            DownloadFileNameResolver.shouldSuppressSpuriousBlobError(
                nowMs = 50_000L,
                lastHandledBlobAtMs = 10_000L,
                lastSavedDownloadAtMs = 10_000L,
                activeBlobTransfers = 0
            )
        )
        assertFalse(
            DownloadFileNameResolver.shouldSuppressSpuriousBlobError(
                nowMs = 10_000L,
                lastHandledBlobAtMs = 0L,
                lastSavedDownloadAtMs = 0L,
                activeBlobTransfers = 0
            )
        )
    }

    @Test
    fun blobDownloadScriptsNeverCallWindowFetchOrSkipTopWindowCache() {
        val docStart = AntigravityConfig.NATIVE_FEEL_INJECTION_SCRIPT
        assertFalse(docStart.contains("!inTopCache"))

        val blobScript = AntigravityConfig.buildBlobDownloadScript(
            blobUrl = "blob:https://antigravity.google.com/1234",
            fallbackFileName = "antigravity-v1.4.38.apk",
            mimeType = "application/vnd.android.package-archive"
        )
        assertFalse(blobScript.contains("fetch(blobUrl)"))
        assertFalse(blobScript.contains("__agyPendingCrossFrameBlob = null"))
    }
}
