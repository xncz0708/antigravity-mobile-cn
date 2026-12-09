package io.github.direraven1143.antigravityremote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class AppUpdaterTest {

    @Test
    fun `isAllowedUpdateUrl permits https github hosts and rejects cleartext or foreign hosts`() {
        assertTrue(AppUpdater.isAllowedUpdateUrl("https://github.com/xncz0708/antigravity-mobile-cn/releases/latest/download/version.json"))
        assertTrue(AppUpdater.isAllowedUpdateUrl("https://api.github.com/repos/xncz0708/antigravity-mobile-cn/releases/latest"))
        assertTrue(AppUpdater.isAllowedUpdateUrl("https://objects.githubusercontent.com/github-production-release-asset/foo.apk"))
        assertTrue(AppUpdater.isAllowedUpdateUrl("https://release-assets.githubusercontent.com/bar.apk"))

        assertFalse(AppUpdater.isAllowedUpdateUrl("http://github.com/xncz0708/antigravity-mobile-cn/releases"))
        assertFalse(AppUpdater.isAllowedUpdateUrl("https://evil.com/app.apk"))
        assertFalse(AppUpdater.isAllowedUpdateUrl("https://github.com.evil.com/app.apk"))
        assertFalse(AppUpdater.isAllowedUpdateUrl("http://127.0.0.1:8080/app.apk"))
        assertFalse(AppUpdater.isAllowedUpdateUrl(""))
        assertFalse(AppUpdater.isAllowedUpdateUrl(null))
    }

    @Test
    fun `isNewerVersion checks versionCode first and falls back to semantic version`() {
        assertTrue(AppUpdater.isNewerVersion(74L, "1.5.2-cn", 73L, "1.5.1-cn"))
        assertFalse(AppUpdater.isNewerVersion(73L, "1.5.1-cn", 73L, "1.5.1-cn"))
        assertFalse(AppUpdater.isNewerVersion(72L, "1.5.0-cn", 73L, "1.5.1-cn"))

        // Fallback when remote versionCode is unavailable (e.g. GitHub API tag only)
        assertTrue(AppUpdater.isNewerVersion(0L, "v1.5.2-cn", 73L, "1.5.1-cn"))
        assertFalse(AppUpdater.isNewerVersion(0L, "v1.5.1-cn", 73L, "1.5.1-cn"))
        assertTrue(AppUpdater.isNewerVersion(0L, "1.6.0", 73L, "1.5.9-cn"))
    }

    @Test
    fun `parseVersionManifestJson parses valid manifest and rejects tampered url`() {
        val validSha = "a".repeat(64)
        val json = """
            {
              "versionCode": 74,
              "versionName": "1.5.2-cn",
              "sha256": "SHA256:${validSha.uppercase()}",
              "apkUrl": "https://github.com/xncz0708/antigravity-mobile-cn/releases/download/v1.5.2-cn/Antigravity-Mobile-CN-release.apk",
              "releasePageUrl": "https://github.com/xncz0708/antigravity-mobile-cn/releases/tag/v1.5.2-cn",
              "notes": "新增 OTA 应用内检查更新",
              "sizeBytes": 2415114
            }
        """.trimIndent()
        val parsed = AppUpdater.parseVersionManifestJson(json)
        assertNotNull(parsed)
        assertEquals(74L, parsed!!.versionCode)
        assertEquals("1.5.2-cn", parsed.versionName)
        assertEquals(validSha, parsed.sha256)
        assertEquals(2415114L, parsed.sizeBytes)

        val untrustedUrlJson = json.replace("https://github.com", "https://attacker.example")
        assertNull(AppUpdater.parseVersionManifestJson(untrustedUrlJson))
    }

    @Test
    fun `parseGitHubReleaseApiJson extracts apk asset digest and version json asset`() {
        val digestHex = "b".repeat(64)
        val apiJson = """
            {
              "tag_name": "v1.5.2-cn",
              "html_url": "https://github.com/xncz0708/antigravity-mobile-cn/releases/tag/v1.5.2-cn",
              "body": "Release notes",
              "assets": [
                {
                  "name": "version.json",
                  "browser_download_url": "https://github.com/xncz0708/antigravity-mobile-cn/releases/download/v1.5.2-cn/version.json"
                },
                {
                  "name": "Antigravity-Mobile-CN-release.apk",
                  "browser_download_url": "https://github.com/xncz0708/antigravity-mobile-cn/releases/download/v1.5.2-cn/Antigravity-Mobile-CN-release.apk",
                  "digest": "sha256:$digestHex",
                  "size": 2500000
                }
              ]
            }
        """.trimIndent()
        val (fallback, manifestUrl) = AppUpdater.parseGitHubReleaseApiJson(apiJson)
        assertNotNull(fallback)
        assertEquals("1.5.2-cn", fallback!!.versionName)
        assertEquals(digestHex, fallback.sha256)
        assertEquals(2500000L, fallback.sizeBytes)
        assertEquals(
            "https://github.com/xncz0708/antigravity-mobile-cn/releases/download/v1.5.2-cn/version.json",
            manifestUrl
        )
    }

    @Test
    fun `computeSha256Hex matches known digest and cleanupOtaCacheDir removes stale files`() {
        val tempDir = Files.createTempDirectory("ota_test").toFile()
        try {
            val sample = File(tempDir, "sample.apk")
            sample.writeBytes("abc".toByteArray(Charsets.UTF_8))
            assertEquals(
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                AppUpdater.computeSha256Hex(sample)
            )

            val part = File(tempDir, "Antigravity-CN-74.apk.part").apply { writeText("partial") }
            val oldApk = File(tempDir, "Antigravity-CN-72.apk").apply {
                writeText("old")
                setLastModified(1000L)
            }
            val keepApk = File(tempDir, "Antigravity-CN-74.apk").apply { writeText("ready") }

            val removed = AppUpdater.cleanupOtaCacheDir(
                otaDir = tempDir,
                keepFileName = keepApk.name,
                maxAgeMs = 10_000L,
                nowMs = 500_000L
            )
            assertEquals(2, removed)
            assertFalse(part.exists())
            assertFalse(oldApk.exists())
            assertTrue(keepApk.exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
