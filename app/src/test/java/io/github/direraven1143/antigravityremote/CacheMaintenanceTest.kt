package io.github.direraven1143.antigravityremote

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CacheMaintenanceTest {

    @Test
    fun triggersAutoCleanOnVersionUpgradeOnly() {
        assertTrue(
            CacheMaintenance.shouldAutoCleanOnStartup(
                lastVersionCode = 27L,
                currentVersionCode = 28L
            )
        )
        assertTrue(
            CacheMaintenance.shouldAutoCleanOnStartup(
                lastVersionCode = -1L,
                currentVersionCode = 28L
            )
        )
        assertFalse(
            CacheMaintenance.shouldAutoCleanOnStartup(
                lastVersionCode = 28L,
                currentVersionCode = 28L
            )
        )
        assertFalse(
            CacheMaintenance.shouldAutoCleanOnStartup(
                lastVersionCode = 28L,
                currentVersionCode = -1L
            )
        )
    }

    @Test
    fun prunesOnlyStaleManagedTempFiles() {
        val tempDir = Files.createTempDirectory("agy_cache_test").toFile()
        try {
            val now = 1_700_000_000_000L
            val stalePhoto = File(tempDir, "agy_capture_1.jpg").apply {
                writeBytes(ByteArray(128))
                setLastModified(now - CacheMaintenance.DEFAULT_TEMP_FILE_MAX_AGE_MS - 10_000L)
            }
            val freshPhoto = File(tempDir, "agy_capture_2.jpg").apply {
                writeBytes(ByteArray(128))
                setLastModified(now - 60_000L)
            }
            val staleProbe = File(tempDir, "apk_probe_1.apk").apply {
                writeBytes(ByteArray(256))
                setLastModified(now - CacheMaintenance.DEFAULT_TEMP_FILE_MAX_AGE_MS - 5_000L)
            }
            val unrelated = File(tempDir, "other.txt").apply {
                writeText("keep")
                setLastModified(now - CacheMaintenance.DEFAULT_TEMP_FILE_MAX_AGE_MS - 10_000L)
            }

            val deleted = CacheMaintenance.pruneTempFiles(tempDir, nowMs = now)
            assertEquals(2, deleted)
            assertFalse(stalePhoto.exists())
            assertFalse(staleProbe.exists())
            assertTrue(freshPhoto.exists())
            assertTrue(unrelated.exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun prunesExpiredUploadOptFilesDuringStartupMaintenance() {
        val tempDir = Files.createTempDirectory("agy_upload_opt_test").toFile()
        try {
            val now = 1_700_000_000_000L
            val uploadOptDir = File(tempDir, ImageUploadOptimizer.CACHE_SUBDIR).apply { mkdirs() }
            val staleUpload = File(uploadOptDir, "old_shot_1.jpg").apply {
                writeBytes(ByteArray(512))
                setLastModified(now - ImageUploadOptimizer.MAX_CACHE_AGE_MS - 60_000L)
            }
            val freshUpload = File(uploadOptDir, "recent_shot_2.jpg").apply {
                writeBytes(ByteArray(512))
                setLastModified(now - 60_000L)
            }

            val deleted = CacheMaintenance.pruneTempFiles(tempDir, nowMs = now)
            assertEquals(1, deleted)
            assertFalse(staleUpload.exists())
            assertTrue(freshUpload.exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun clearsNestedCacheDirectoryAndReportsFreedBytes() {
        val tempDir = Files.createTempDirectory("agy_clear_test").toFile()
        try {
            val sub = File(tempDir, "WebView/Default/HTTP Cache").apply { mkdirs() }
            File(sub, "entry_1").writeBytes(ByteArray(2048))
            File(tempDir, "shader_cache").writeBytes(ByteArray(1024))

            assertEquals(3072L, CacheMaintenance.computeDirectorySizeBytes(tempDir))
            val freed = CacheMaintenance.clearDirectoryContents(tempDir)
            assertEquals(3072L, freed)
            assertTrue(tempDir.exists())
            assertEquals(0L, CacheMaintenance.computeDirectorySizeBytes(tempDir))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun formatsCacheSizesReadably() {
        assertEquals("512 B", CacheMaintenance.formatCacheSize(512L))
        assertEquals("42 KB", CacheMaintenance.formatCacheSize(42L * 1024L))
        assertEquals("160.0 MB", CacheMaintenance.formatCacheSize(160L * 1024L * 1024L))
    }

    @Test
    fun clearsWebViewProfileCachesWhilePreservingAuthAndStorage() {
        val fakeDataDir = Files.createTempDirectory("agy_wv_profile_test").toFile()
        try {
            val defaultDir = File(fakeDataDir, "app_webview/Default").apply { mkdirs() }
            val codeCache = File(defaultDir, "Code Cache/js").apply { mkdirs() }
            val swCache = File(defaultDir, "Service Worker/CacheStorage").apply { mkdirs() }
            val gpuCache = File(defaultDir, "GPUCache").apply { mkdirs() }
            File(codeCache, "bundle.bin").writeBytes(ByteArray(2048))
            File(swCache, "index").writeBytes(ByteArray(1024))
            File(gpuCache, "shader").writeBytes(ByteArray(512))

            val cookies = File(defaultDir, "Cookies").apply { writeText("google-session") }
            val localStorage = File(defaultDir, "Local Storage/leveldb").apply { mkdirs() }
            val lsFile = File(localStorage, "000003.log").apply { writeText("prefs") }
            val idb = File(defaultDir, "IndexedDB/db").apply { mkdirs() }
            val idbFile = File(idb, "data").apply { writeText("keep") }

            val freed = CacheMaintenance.clearWebViewProfileCaches(fakeDataDir)
            assertEquals(3584L, freed)
            assertEquals(0L, CacheMaintenance.computeDirectorySizeBytes(codeCache))
            assertEquals(0L, CacheMaintenance.computeDirectorySizeBytes(swCache))
            assertEquals(0L, CacheMaintenance.computeDirectorySizeBytes(gpuCache))
            assertTrue(cookies.exists())
            assertEquals("google-session", cookies.readText())
            assertTrue(lsFile.exists())
            assertTrue(idbFile.exists())
        } finally {
            fakeDataDir.deleteRecursively()
        }
    }

    @Test
    fun clearNonWebViewCacheSkipsLiveWebViewDir() {
        val fakeCacheDir = Files.createTempDirectory("agy_live_cache_test").toFile()
        try {
            val wvDir = File(fakeCacheDir, "WebView/Default/HTTP Cache").apply { mkdirs() }
            val wvFile = File(wvDir, "live_entry").apply { writeBytes(ByteArray(4096)) }
            val tempFile = File(fakeCacheDir, "agy_capture_9.jpg").apply { writeBytes(ByteArray(512)) }

            val freed = CacheMaintenance.clearNonWebViewCacheContents(fakeCacheDir)
            assertEquals(512L, freed)
            assertFalse(tempFile.exists())
            assertTrue(wvFile.exists())
        } finally {
            fakeCacheDir.deleteRecursively()
        }
    }
}
