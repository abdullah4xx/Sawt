package com.example.audio.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.media.AudioDeviceInfo
import com.example.audio.visual.AudioDeviceVisualCategory
import com.example.audio.visual.DeviceClassificationHint

/**
 * Converts Android Bluetooth and AudioDeviceInfo metadata into transport-agnostic
 * [DeviceClassificationHint] objects for the Universal Audio Device Visual Library.
 */
object DeviceIdentification {
    @SuppressLint("MissingPermission")
    fun isAudioDevice(device: BluetoothDevice): Boolean {
        val btClass = runCatching { device.bluetoothClass }.getOrNull()
        val major = btClass?.majorDeviceClass ?: 0
        if (major == BluetoothClass.Device.Major.AUDIO_VIDEO) return true
        val uuids = runCatching { device.uuids }.getOrNull().orEmpty()
        if (uuids.any { uuid ->
                val s = uuid.uuid.toString().uppercase()
                s.startsWith("0000110B") || // A2DP Sink
                    s.startsWith("0000110D") || // Advanced Audio Distribution
                    s.startsWith("0000111E") || // Handsfree
                    s.startsWith("00001108") || // Headset
                    s.startsWith("0000180F")    // Battery Service (commonly on BLE headsets)
            }
        ) {
            return true
        }
        val name = runCatching { device.name }.getOrNull().orEmpty().lowercase()
        return name.contains("airpod") ||
            name.contains("beats") ||
            name.contains("powerbeats") ||
            name.contains("buds") ||
            name.contains("earbud") ||
            name.contains("freebuds") ||
            name.contains("ear (") ||
            name.contains("headphone") ||
            name.contains("headset") ||
            name.contains("soundcore") ||
            name.contains("liberty") ||
            name.contains("bose") ||
            name.contains("wh-") ||
            name.contains("wf-") ||
            name.contains("tws") ||
            name.contains("speaker")
    }

    @SuppressLint("MissingPermission")
    fun buildHint(
        device: BluetoothDevice,
        audioOutput: AudioDeviceInfo?,
        battery: BatterySnapshot,
        protocolSubHint: String?,
        userOverride: AudioDeviceVisualCategory?,
    ): DeviceClassificationHint {
        val name = runCatching { device.name }.getOrNull().orEmpty()
        val btClass = runCatching { device.bluetoothClass }.getOrNull()
        return DeviceClassificationHint(
            normalizedName = name.trim().lowercase(),
            majorDeviceClass = btClass?.majorDeviceClass ?: 0,
            deviceClass = btClass?.deviceClass ?: 0,
            audioOutputType = audioOutput?.type ?: 0,
            protocolSubHint = protocolSubHint,
            hasSeparateBudTelemetry = battery.left?.percent != null || battery.right?.percent != null,
            hasCaseTelemetry = battery.case?.percent != null,
            userOverride = userOverride,
        )
    }
}
