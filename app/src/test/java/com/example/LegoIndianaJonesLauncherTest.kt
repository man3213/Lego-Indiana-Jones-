package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.GpuInfo
import com.example.data.GpuInfoDetector
import com.example.data.GraphicsSettings
import com.example.data.LauncherRepository
import com.example.data.LegoIndianaJonesCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LegoIndianaJonesLauncherTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected non-blank app_name", appName.isNotBlank())
        assertEquals("Lego Indiana Jones", appName)
    }

    @Test
    fun `default fps and audio match native lego indiana jones psp`() {
        val defaults = GraphicsSettings()
        assertEquals(30, defaults.targetFps)
        assertEquals("0", defaults.frameskip)
        assertEquals(GraphicsSettings.AUDIO_MODE_ULTRA_LOW, defaults.audioMode)
        assertFalse(defaults.audioMuted)
        assertFalse(defaults.cacheIsoInRam)
    }

    @Test
    fun `gpu cache persists and invalidates on firmware fingerprint change`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val info = GpuInfo(
            renderer = "Mali-G57 MC2",
            vendor = "ARM",
            glVersion = "OpenGL ES 3.2",
            glesMajor = 3,
            detected = true
        )
        GpuInfoDetector.writePersistedCache(context, info, fingerprint = "fp-v1")
        val hit = GpuInfoDetector.readPersistedCache(context, expectedFingerprint = "fp-v1")
        assertNotNull(hit)
        assertEquals("Mali-G57 MC2", hit?.renderer)
        assertEquals(3, hit?.glesMajor)

        val miss = GpuInfoDetector.readPersistedCache(context, expectedFingerprint = "fp-v2")
        assertNull(miss)
    }

    @Test
    fun `disc validation cache hits on identical metadata and invalidates on size or mtime change`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LauncherRepository(context)
        val fakeFile = File(repo.getGamesDir(), "LEGO_Indiana_Jones_ULUS10365.chd")
        fakeFile.writeBytes(ByteArray(128) { 0x42 })
        try {
            val first = repo.validateGameFileCached(fakeFile, fakeFile.name)
            assertTrue("Expected valid CHD fallback", first is LegoIndianaJonesCheck.Valid)

            val size = fakeFile.length()
            val mtime = fakeFile.lastModified()
            assertTrue(repo.getCachedValidation(fakeFile.absolutePath, size, mtime) is LegoIndianaJonesCheck.Valid)
            assertNull(repo.getCachedValidation(fakeFile.absolutePath, size + 1L, mtime))
            assertNull(repo.getCachedValidation(fakeFile.absolutePath, size, mtime + 5000L))

            repo.clearCachedValidation(fakeFile.absolutePath)
            assertNull(repo.getCachedValidation(fakeFile.absolutePath, size, mtime))
        } finally {
            repo.clearCachedValidation(fakeFile.absolutePath)
            fakeFile.delete()
        }
    }
}
