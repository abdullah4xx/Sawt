package com.example.audio.bluetooth

import com.example.audio.visual.AudioDeviceVisualCategory
import com.example.audio.visual.DeviceVisualSpec

enum class BatteryDataStatus {
    AVAILABLE,
    UNSUPPORTED,
    UNKNOWN,
    STALE,
    DISCONNECTED,
}

enum class BatterySource {
    HFP_SYSTEM,
    OS_METADATA,
    BLE_GATT_BAS,
    BLE_CONTINUITY_ADV,
    BLE_FAST_PAIR_ADV,
    NONE,
}

enum class BatteryReliability {
    HIGH,
    MEDIUM,
    LOW,
    NONE,
}

data class BatteryReading(
    val percent: Int? = null,
    val isCharging: Boolean = false,
    val status: BatteryDataStatus = BatteryDataStatus.UNKNOWN,
    val source: BatterySource = BatterySource.NONE,
    val reliability: BatteryReliability = BatteryReliability.NONE,
    val updatedAtMs: Long = 0L,
) {
    val isFresh: Boolean
        get() = percent != null && status == BatteryDataStatus.AVAILABLE
}

data class BatterySnapshot(
    val left: BatteryReading? = null,
    val right: BatteryReading? = null,
    val case: BatteryReading? = null,
    val main: BatteryReading? = null,
    val isCaseOpen: Boolean? = null,
    val leftInEar: Boolean? = null,
    val rightInEar: Boolean? = null,
    val lastUpdatedMs: Long = 0L,
) {
    val hasAnyRealReading: Boolean
        get() = listOfNotNull(left, right, case, main).any { it.percent != null }

    val primaryPercent: Int?
        get() = main?.percent
            ?: listOfNotNull(left?.percent, right?.percent).takeIf { it.isNotEmpty() }?.minOrNull()
            ?: case?.percent
}

data class AudioCodecInfo(
    val name: String,
    val sampleRateHz: Int? = null,
    val bitsPerSample: Int? = null,
    val channelMode: String? = null,
)

data class AudioCapabilities(
    val activeCodec: AudioCodecInfo? = null,
    val supportedSampleRatesHz: List<Int> = emptyList(),
    val channelCounts: List<Int> = emptyList(),
    val profiles: List<String> = emptyList(),
    val hasMicrophone: Boolean = false,
    val outputRouteLabel: String? = null,
    val isActiveOutput: Boolean = false,
)

data class DiscoveredAudioDevice(
    val address: String,
    val hardwareName: String,
    val customName: String? = null,
    val isConnected: Boolean = false,
    val isActiveOutput: Boolean = false,
    val isPaired: Boolean = false,
    val isFavorite: Boolean = false,
    val majorDeviceClass: Int = 0,
    val deviceClass: Int = 0,
    val deviceType: Int = 0,
    val battery: BatterySnapshot = BatterySnapshot(),
    val audio: AudioCapabilities = AudioCapabilities(),
    val visualSpec: DeviceVisualSpec,
    val userVisualOverride: AudioDeviceVisualCategory? = null,
    val detectedModelName: String? = null,
    val lastSeenMs: Long = 0L,
) {
    val displayName: String
        get() = customName?.takeIf { it.isNotBlank() } ?: hardwareName.ifBlank { address }
}

data class DevicePreferenceRecord(
    val address: String,
    val customName: String? = null,
    val isFavorite: Boolean = false,
    val visualOverride: AudioDeviceVisualCategory? = null,
    val lastSeenMs: Long = 0L,
    val lastKnownHardwareName: String = "",
)

data class SmartAudioSettings(
    val autoPlayPauseOnConnection: Boolean = true,
    val wearDetectionEnabled: Boolean = true,
    val lowBatteryAlertsEnabled: Boolean = true,
    val lowBatteryThreshold: Int = 20,
    val connectionNotificationsEnabled: Boolean = false,
)

data class BluetoothEngineState(
    val hasPermission: Boolean = false,
    val isBluetoothEnabled: Boolean = false,
    val isBleScanning: Boolean = false,
    val devices: List<DiscoveredAudioDevice> = emptyList(),
    val activeDevice: DiscoveredAudioDevice? = null,
    val history: List<DevicePreferenceRecord> = emptyList(),
    val smartSettings: SmartAudioSettings = SmartAudioSettings(),
    val lastScanAtMs: Long = 0L,
) {
    val connectedDevices: List<DiscoveredAudioDevice>
        get() = devices.filter { it.isConnected }

    val favoriteDevices: List<DiscoveredAudioDevice>
        get() = devices.filter { it.isFavorite }
}
