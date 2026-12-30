package com.example

import com.example.data.GraphicsSettings
import com.example.nativebridge.LibretroNative
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class LegoIndianaJonesUnitTest {

    @Test
    fun `default audio settings focus on ultra low latency`() {
        val defaults = GraphicsSettings()
        assertEquals(GraphicsSettings.AUDIO_MODE_ULTRA_LOW, defaults.audioMode)
        assertEquals(LibretroNative.AUDIO_MODE_ULTRA_LOW, defaults.audioModeInt())
        assertEquals("low", defaults.ppssppAudioLatencyValue())
        assertEquals(1.0f, defaults.audioVolume, 0.0001f)
        assertFalse(defaults.audioMuted)
    }

    @Test
    fun `audio mode mappers stay aligned with core latency values`() {
        val balanced = GraphicsSettings(audioMode = GraphicsSettings.AUDIO_MODE_BALANCED)
        assertEquals(LibretroNative.AUDIO_MODE_BALANCED, balanced.audioModeInt())
        assertEquals("medium", balanced.ppssppAudioLatencyValue())

        val safe = GraphicsSettings(audioMode = GraphicsSettings.AUDIO_MODE_SAFE)
        assertEquals(LibretroNative.AUDIO_MODE_SAFE, safe.audioModeInt())
        assertEquals("high", safe.ppssppAudioLatencyValue())

        assertEquals(
            GraphicsSettings.AUDIO_MODE_ULTRA_LOW,
            GraphicsSettings.sanitizeAudioMode("invalid_mode")
        )
    }
}
