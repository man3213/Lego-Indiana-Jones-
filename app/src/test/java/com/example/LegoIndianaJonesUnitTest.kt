package com.example

import com.example.data.AudioOutputRoute
import com.example.data.DeviceHardwareProfile
import com.example.data.DeviceTier
import com.example.data.GraphicsSettings
import com.example.nativebridge.LibretroNative
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
        assertFalse(defaults.cacheIsoInRam)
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

    @Test
    fun `audio route resolution prioritizes bluetooth then wired then speaker`() {
        assertEquals(AudioOutputRoute.SPEAKER, AudioOutputRoute.resolveRoute(emptyList()))
        assertEquals(AudioOutputRoute.SPEAKER, AudioOutputRoute.resolveRoute(listOf(2))) // BUILTIN_SPEAKER
        assertEquals(AudioOutputRoute.WIRED_HEADSET, AudioOutputRoute.resolveRoute(listOf(2, 3))) // WIRED_HEADSET
        assertEquals(AudioOutputRoute.WIRED_HEADSET, AudioOutputRoute.resolveRoute(listOf(4))) // WIRED_HEADPHONES
        assertEquals(AudioOutputRoute.WIRED_HEADSET, AudioOutputRoute.resolveRoute(listOf(22))) // USB_HEADSET
        assertEquals(AudioOutputRoute.BLUETOOTH, AudioOutputRoute.resolveRoute(listOf(3, 8))) // A2DP overrides wired
        assertEquals(AudioOutputRoute.BLUETOOTH, AudioOutputRoute.resolveRoute(listOf(7))) // BT SCO
        assertEquals(AudioOutputRoute.BLUETOOTH, AudioOutputRoute.resolveRoute(listOf(26))) // BLE Headset
        assertTrue(AudioOutputRoute.BLUETOOTH.usesBluetoothCushion)
        assertFalse(AudioOutputRoute.SPEAKER.usesBluetoothCushion)
        assertFalse(AudioOutputRoute.WIRED_HEADSET.usesBluetoothCushion)
        assertEquals(LibretroNative.AUDIO_ROUTE_SPEAKER, AudioOutputRoute.SPEAKER.nativeCode)
        assertEquals(LibretroNative.AUDIO_ROUTE_WIRED, AudioOutputRoute.WIRED_HEADSET.nativeCode)
        assertEquals(LibretroNative.AUDIO_ROUTE_BLUETOOTH, AudioOutputRoute.BLUETOOTH.nativeCode)
    }

    @Test
    fun `all device tier recommendations disable full iso ram caching`() {
        DeviceTier.entries.forEach { tier ->
            val profile = DeviceHardwareProfile(
                tier = tier,
                totalRamGb = 12f,
                cpuCores = 8,
                is64Bit = true,
                glesMajor = 3,
                glesVersion = "3.2",
                socHint = "test",
                recommendedFboWidth = 1440,
                recommendedFboHeight = 816,
                summary = "test"
            )
            val recommended = profile.recommendedSettings(GraphicsSettings(cacheIsoInRam = true))
            assertFalse("Expected cacheIsoInRam=false for $tier", recommended.cacheIsoInRam)
            assertEquals(GraphicsSettings.NATIVE_SYSTEM_FPS, recommended.targetFps)
        }
    }
}
