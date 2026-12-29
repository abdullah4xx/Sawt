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
        val btClass = runCatching { device.bluetoothClass }.getOrNull() ?: return false
        val major = btClass.majorDeviceClass
        if (major == BluetoothClass.Device.Major.AUDIO_VIDEO) return true
        val uuids = runCatching { device.uuids }.getOrNull() ?: return false
        return uuids.any { uuid ->
            val s = uuid.uuid.toString().uppercase()
            s.startsWith("0000110B") || // A2DP Sink
                s.startsWith("0000110D") || // Advanced Audio Distribution
                s.startsWith("0000111E") || // Handsfree
                s.startsWith("00001108") || // Headset
                s.startsWith("0000180F")    // Battery Service (commonly on BLE headsets)
        }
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
