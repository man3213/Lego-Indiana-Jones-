package com.example.data

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper

enum class AudioOutputRoute(val label: String, val nativeCode: Int) {
    SPEAKER("Speaker HP", 0),
    WIRED_HEADSET("Headset Kabel", 1),
    BLUETOOTH("Bluetooth", 2);

    val usesBluetoothCushion: Boolean
        get() = this == BLUETOOTH

    companion object {
        private const val TYPE_WIRED_HEADSET = 3
        private const val TYPE_WIRED_HEADPHONES = 4
        private const val TYPE_BLUETOOTH_SCO = 7
        private const val TYPE_BLUETOOTH_A2DP = 8
        private const val TYPE_USB_DEVICE = 11
        private const val TYPE_USB_HEADSET = 22
        private const val TYPE_BLE_HEADSET = 26
        private const val TYPE_BLE_SPEAKER = 27
        private const val TYPE_BLE_BROADCAST = 30

        fun resolveRoute(deviceTypes: Iterable<Int>): AudioOutputRoute {
            var hasWired = false
            for (type in deviceTypes) {
                when (type) {
                    TYPE_BLUETOOTH_A2DP,
                    TYPE_BLUETOOTH_SCO,
                    TYPE_BLE_HEADSET,
                    TYPE_BLE_SPEAKER,
                    TYPE_BLE_BROADCAST -> return BLUETOOTH
                    TYPE_WIRED_HEADSET,
                    TYPE_WIRED_HEADPHONES,
                    TYPE_USB_HEADSET,
                    TYPE_USB_DEVICE -> hasWired = true
                }
            }
            return if (hasWired) WIRED_HEADSET else SPEAKER
        }
    }
}

/**
 * Zero-permission automatic output route monitor using AudioManager.getDevices()
 * and AudioDeviceCallback. Detects transitions between phone speaker, wired/USB
 * headset, and Bluetooth audio so buffer safety adjusts automatically in real time.
 */
class AudioRouteMonitor(
    context: Context,
    private val onRouteChanged: (AudioOutputRoute) -> Unit
) {
    private val audioManager = context.applicationContext.getSystemService(AudioManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var registered = false
    private var lastRoute: AudioOutputRoute? = null

    private val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refreshAndNotify()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refreshAndNotify()
        }
    }

    fun currentRoute(): AudioOutputRoute {
        val manager = audioManager ?: return AudioOutputRoute.SPEAKER
        return try {
            val outputs = manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            AudioOutputRoute.resolveRoute(outputs.map { it.type })
        } catch (_: Throwable) {
            AudioOutputRoute.SPEAKER
        }
    }

    fun start() {
        if (registered) return
        val manager = audioManager
        if (manager != null) {
            try {
                manager.registerAudioDeviceCallback(callback, mainHandler)
                registered = true
            } catch (_: Throwable) {
                registered = false
            }
        }
        refreshAndNotify(force = true)
    }

    fun stop() {
        if (!registered) return
        try {
            audioManager?.unregisterAudioDeviceCallback(callback)
        } catch (_: Throwable) {}
        registered = false
    }

    private fun refreshAndNotify(force: Boolean = false) {
        val next = currentRoute()
        if (force || next != lastRoute) {
            lastRoute = next
            onRouteChanged(next)
        }
    }
}
