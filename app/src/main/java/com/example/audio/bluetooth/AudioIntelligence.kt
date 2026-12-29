package com.example.audio.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothDevice
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build

/**
 * Extracts real, OS-exposed audio route, profile, microphone, sample-rate, and codec details.
 * Never fabricates codecs or capabilities that Android does not actually report.
 */
object AudioIntelligence {
    fun getBluetoothOutputDevices(audioManager: AudioManager?): List<AudioDeviceInfo> {
        if (audioManager == null) return emptyList()
        return runCatching {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).filter { info ->
                info.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    info.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        (info.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                            info.type == AudioDeviceInfo.TYPE_BLE_SPEAKER ||
                            info.type == AudioDeviceInfo.TYPE_BLE_BROADCAST))
            }
        }.getOrDefault(emptyList())
    }

    fun hasMatchingBluetoothInput(audioManager: AudioManager?, productName: String?): Boolean {
        if (audioManager == null) return false
        return runCatching {
            audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS).any { input ->
                val isBtInput = input.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        input.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
                isBtInput && (productName.isNullOrBlank() || input.productName?.toString().equals(productName, ignoreCase = true))
            }
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    fun inspectCapabilities(
        device: BluetoothDevice,
        audioOutput: AudioDeviceInfo?,
        audioManager: AudioManager?,
        a2dpProxy: BluetoothA2dp?,
        isHfpConnected: Boolean,
        isA2dpConnected: Boolean,
    ): AudioCapabilities {
        val profiles = mutableListOf<String>()
        if (isA2dpConnected) profiles.add("A2DP")
        if (isHfpConnected) profiles.add("HFP")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && audioOutput?.type == AudioDeviceInfo.TYPE_BLE_HEADSET) {
            profiles.add("LE Audio")
        }

        val codec = if (a2dpProxy != null && isA2dpConnected) {
            readA2dpCodecSafely(a2dpProxy, device)
        } else {
            null
        }

        val rates = audioOutput?.sampleRates?.distinct()?.sorted().orEmpty()
        val channels = audioOutput?.channelCounts?.distinct()?.sorted().orEmpty()
        val routeLabel = audioOutput?.let { labelForOutputType(it.type) }
        val productName = audioOutput?.productName?.toString()
        val hasMic = isHfpConnected || hasMatchingBluetoothInput(audioManager, productName)

        return AudioCapabilities(
            activeCodec = codec,
            supportedSampleRatesHz = rates,
            channelCounts = channels,
            profiles = profiles,
            hasMicrophone = hasMic,
            outputRouteLabel = routeLabel,
            isActiveOutput = audioOutput != null,
        )
    }

    private fun labelForOutputType(type: Int): String =
        when {
            type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth A2DP"
            type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth SCO"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && type == AudioDeviceInfo.TYPE_BLE_HEADSET -> "LE Audio Headset"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && type == AudioDeviceInfo.TYPE_BLE_SPEAKER -> "LE Audio Speaker"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && type == AudioDeviceInfo.TYPE_BLE_BROADCAST -> "Auracast Broadcast"
            else -> "Bluetooth Audio"
        }

    /**
     * Reads active A2DP codec via reflection on public system service proxy.
     * Gracefully returns null on Android builds where OEMs/OS restrict codec introspection.
     */
    private fun readA2dpCodecSafely(a2dp: BluetoothA2dp, device: BluetoothDevice): AudioCodecInfo? =
        runCatching {
            val method = a2dp.javaClass.getMethod("getCodecStatus", BluetoothDevice::class.java)
            val status = method.invoke(a2dp, device) ?: return@runCatching null
            val config = status.javaClass.getMethod("getCodecConfig").invoke(status) ?: return@runCatching null
            val codecType = (config.javaClass.getMethod("getCodecType").invoke(config) as? Int) ?: return@runCatching null
            val sampleRateMask = (config.javaClass.getMethod("getSampleRate").invoke(config) as? Int) ?: 0
            val bitsMask = (config.javaClass.getMethod("getBitsPerSample").invoke(config) as? Int) ?: 0
            val channelMask = (config.javaClass.getMethod("getChannelMode").invoke(config) as? Int) ?: 0

            val codecName = when (codecType) {
                0 -> "SBC"
                1 -> "AAC"
                2 -> "aptX"
                3 -> "aptX HD"
                4 -> "LDAC"
                5 -> "LC3"
                else -> "Codec #$codecType"
            }
            val sampleRate = when {
                (sampleRateMask and 0x20) != 0 -> 192000
                (sampleRateMask and 0x10) != 0 -> 176400
                (sampleRateMask and 0x08) != 0 -> 96000
                (sampleRateMask and 0x04) != 0 -> 88200
                (sampleRateMask and 0x02) != 0 -> 48000
                (sampleRateMask and 0x01) != 0 -> 44100
                else -> null
            }
            val bits = when {
                (bitsMask and 0x04) != 0 -> 32
                (bitsMask and 0x02) != 0 -> 24
                (bitsMask and 0x01) != 0 -> 16
                else -> null
            }
            val mode = when {
                (channelMask and 0x02) != 0 -> "Stereo"
                (channelMask and 0x01) != 0 -> "Mono"
                else -> null
            }
            AudioCodecInfo(
                name = codecName,
                sampleRateHz = sampleRate,
                bitsPerSample = bits,
                channelMode = mode,
            )
        }.getOrNull()
}
