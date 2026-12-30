package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.GraphicsSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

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
    }
}
