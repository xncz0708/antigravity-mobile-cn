package io.github.direraven1143.antigravityremote

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageUploadOptimizerTest {

    @Test
    fun skipsNonImagesGifsAndSvgs() {
        assertTrue(ImageUploadOptimizer.shouldSkipByMimeType(null))
        assertTrue(ImageUploadOptimizer.shouldSkipByMimeType("application/pdf"))
        assertTrue(ImageUploadOptimizer.shouldSkipByMimeType("image/gif"))
        assertTrue(ImageUploadOptimizer.shouldSkipByMimeType("image/svg+xml"))
        assertFalse(ImageUploadOptimizer.shouldSkipByMimeType("image/png"))
        assertFalse(ImageUploadOptimizer.shouldSkipByMimeType("IMAGE/JPEG"))
        assertFalse(ImageUploadOptimizer.shouldSkipByMimeType("image/webp"))
    }

    @Test
    fun sanitizesFilenamesAndProducesUniqueJpgOutputs() {
        assertEquals("屏幕截图_01", ImageUploadOptimizer.sanitizeBaseName("屏幕截图/01.png"))
        assertEquals("image", ImageUploadOptimizer.sanitizeBaseName("..."))
        assertEquals("image", ImageUploadOptimizer.sanitizeBaseName("   "))

        val first = ImageUploadOptimizer.buildUniqueOutputFilename("photo.heic", index = 0, timestampMs = 1000L, seq = 1)
        val second = ImageUploadOptimizer.buildUniqueOutputFilename("photo.heic", index = 0, timestampMs = 1000L, seq = 2)
        assertTrue(first.endsWith(".jpg"))
        assertTrue(second.endsWith(".jpg"))
        assertNotEquals(first, second)
    }

    @Test
    fun cleanupExpiredFilesInDirDeletesOnlyExpiredEntries() {
        val dir = Files.createTempDirectory("agy_opt_unit").toFile()
        try {
            val now = 1_700_000_000_000L
            val stale = File(dir, "old.jpg").apply {
                writeBytes(ByteArray(32))
                setLastModified(now - ImageUploadOptimizer.MAX_CACHE_AGE_MS - 1_000L)
            }
            val fresh = File(dir, "new.jpg").apply {
                writeBytes(ByteArray(32))
                setLastModified(now - 60_000L)
            }
            val removed = ImageUploadOptimizer.cleanupExpiredFilesInDir(dir, nowMs = now)
            assertEquals(1, removed)
            assertFalse(stale.exists())
            assertTrue(fresh.exists())
        } finally {
            dir.deleteRecursively()
        }
    }
}
