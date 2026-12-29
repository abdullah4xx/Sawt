package com.example.audio.bluetooth

import android.bluetooth.le.ScanRecord
import android.os.ParcelUuid
import java.util.UUID

/**
 * Decoded telemetry returned by any pluggable Bluetooth protocol parser.
 * Returning null means the frame does not belong to this plugin or carries no valid telemetry.
 */
data class ParsedTelemetryFrame(
    val protocolSubHint: String? = null,
    val leftBattery: Int? = null,
    val rightBattery: Int? = null,
    val caseBattery: Int? = null,
    val isLeftCharging: Boolean = false,
    val isRightCharging: Boolean = false,
    val isCaseCharging: Boolean = false,
    val isCaseOpen: Boolean? = null,
    val leftInEar: Boolean? = null,
    val rightInEar: Boolean? = null,
    val source: BatterySource,
    val reliability: BatteryReliability,
)

/**
 * Extensible plugin contract so support for new headset protocols can be added without modifying
 * the core discovery or connection engine.
 */
interface DeviceProtocolPlugin {
    val id: String
    fun parseAdvertisement(record: ScanRecord, timestampMs: Long): ParsedTelemetryFrame?
}

/**
 * Clean-room parser for publicly documented BLE Proximity Pairing broadcast frames
 * (Manufacturer ID 0x004C, message type 0x07). Strictly read-only, zero copied GPL code.
 */
object ProximityPairingProtocolPlugin : DeviceProtocolPlugin {
    override val id: String = "proximity_pairing_0x004c"
    private const val MANUFACTURER_ID = 0x004C
    private const val MSG_TYPE_PROXIMITY_PAIRING = 0x07

    override fun parseAdvertisement(record: ScanRecord, timestampMs: Long): ParsedTelemetryFrame? {
        val data = record.getManufacturerSpecificData(MANUFACTURER_ID) ?: return null
        return parseBytes(data)
    }

    internal fun parseBytes(data: ByteArray): ParsedTelemetryFrame? {
        if (data.size < 11) return null
        val type = data[0].toInt() and 0xFF
        val length = data[1].toInt() and 0xFF
        if (type != MSG_TYPE_PROXIMITY_PAIRING || length < 9) return null

        val modelCode = ((data[3].toInt() and 0xFF) shl 8) or (data[4].toInt() and 0xFF)
        val statusByte = data[5].toInt() and 0xFF
        val podsBatteryByte = data[6].toInt() and 0xFF
        val flagsAndCaseByte = data[7].toInt() and 0xFF
        val lidByte = data[8].toInt() and 0xFF

        val isPrimaryLeft = (statusByte and 0x20) != 0
        val rawFirstPod = (podsBatteryByte shr 4) and 0x0F
        val rawSecondPod = podsBatteryByte and 0x0F
        val rawCase = flagsAndCaseByte and 0x0F

        val chargingFirst = (flagsAndCaseByte and 0x10) != 0
        val chargingSecond = (flagsAndCaseByte and 0x20) != 0
        val chargingCase = (flagsAndCaseByte and 0x40) != 0

        val firstInEar = (statusByte and 0x02) != 0
        val secondInEar = (statusByte and 0x08) != 0
        val lidOpen = (lidByte and 0x08) == 0

        val leftRaw = if (isPrimaryLeft) rawFirstPod else rawSecondPod
        val rightRaw = if (isPrimaryLeft) rawSecondPod else rawFirstPod
        val leftChg = if (isPrimaryLeft) chargingFirst else chargingSecond
        val rightChg = if (isPrimaryLeft) chargingSecond else chargingFirst
        val leftEar = if (isPrimaryLeft) firstInEar else secondInEar
        val rightEar = if (isPrimaryLeft) secondInEar else firstInEar

        val leftPct = decodeStepToPercent(leftRaw)
        val rightPct = decodeStepToPercent(rightRaw)
        val casePct = decodeStepToPercent(rawCase)
        if (leftPct == null && rightPct == null && casePct == null) return null

        val subHint = when (modelCode) {
            0x0A20, 0x0F20, 0x1F20 -> "over_ear"
            0x0E20, 0x1420, 0x2420 -> "stem_in_ear"
            0x0220, 0x0F13, 0x1320, 0x1920 -> "stem_open"
            0x0B20, 0x0C20, 0x1120, 0x1D20 -> "ear_hook"
            0x1020, 0x1220, 0x1620, 0x1720 -> "stemless"
            else -> null
        }

        return ParsedTelemetryFrame(
            protocolSubHint = subHint,
            leftBattery = leftPct,
            rightBattery = rightPct,
            caseBattery = casePct,
            isLeftCharging = leftPct != null && leftChg,
            isRightCharging = rightPct != null && rightChg,
            isCaseCharging = casePct != null && chargingCase,
            isCaseOpen = if (casePct != null) lidOpen else null,
            leftInEar = if (leftPct != null) leftEar else null,
            rightInEar = if (rightPct != null) rightEar else null,
            source = BatterySource.BLE_CONTINUITY_ADV,
            reliability = BatteryReliability.MEDIUM,
        )
    }

    /** Public protocol encodes 0..10 in 10% increments; 0x0F means disconnected/unavailable. */
    private fun decodeStepToPercent(nibble: Int): Int? =
        if (nibble in 0..10) (nibble * 10).coerceIn(0, 100) else null
}

/**
 * Clean-room parser for standard public Fast Pair Battery Notification BLE frames (UUID 0xFE2C).
 */
object FastPairBatteryProtocolPlugin : DeviceProtocolPlugin {
    override val id: String = "fast_pair_0xfe2c"
    private val FAST_PAIR_UUID: ParcelUuid =
        ParcelUuid(UUID.fromString("0000FE2C-0000-1000-8000-00805F9B34FB"))

    override fun parseAdvertisement(record: ScanRecord, timestampMs: Long): ParsedTelemetryFrame? {
        val data = record.getServiceData(FAST_PAIR_UUID) ?: return null
        return parseServiceData(data)
    }

    internal fun parseServiceData(data: ByteArray): ParsedTelemetryFrame? {
        // Locate optional battery data TLV (type 0x3 = show UI, 0x4 = hide UI)
        var i = 0
        while (i < data.size) {
            val header = data[i].toInt() and 0xFF
            val len = (header shr 4) and 0x0F
            val type = header and 0x0F
            if (len == 0) {
                i += 1
                continue
            }
            if ((type == 0x03 || type == 0x04) && len >= 3 && i + len < data.size) {
                val bLeft = data[i + 1].toInt() and 0xFF
                val bRight = data[i + 2].toInt() and 0xFF
                val bCase = data[i + 3].toInt() and 0xFF
                val leftPct = (bLeft and 0x7F).takeIf { it in 0..100 }
                val rightPct = (bRight and 0x7F).takeIf { it in 0..100 }
                val casePct = (bCase and 0x7F).takeIf { it in 0..100 }
                if (leftPct == null && rightPct == null && casePct == null) return null
                return ParsedTelemetryFrame(
                    protocolSubHint = null,
                    leftBattery = leftPct,
                    rightBattery = rightPct,
                    caseBattery = casePct,
                    isLeftCharging = leftPct != null && (bLeft and 0x80) != 0,
                    isRightCharging = rightPct != null && (bRight and 0x80) != 0,
                    isCaseCharging = casePct != null && (bCase and 0x80) != 0,
                    source = BatterySource.BLE_FAST_PAIR_ADV,
                    reliability = BatteryReliability.HIGH,
                )
            }
            i += len + 1
        }
        return null
    }
}

/**
 * Central plugin registry allowing additional device protocols to be plugged in cleanly.
 */
object DeviceProtocolPluginRegistry {
    private val plugins: MutableList<DeviceProtocolPlugin> =
        mutableListOf(
            FastPairBatteryProtocolPlugin,
            ProximityPairingProtocolPlugin,
        )

    fun register(plugin: DeviceProtocolPlugin) {
        if (plugins.none { it.id == plugin.id }) {
            plugins.add(plugin)
        }
    }

    fun parse(record: ScanRecord, timestampMs: Long): ParsedTelemetryFrame? {
        for (plugin in plugins) {
            val result = runCatching { plugin.parseAdvertisement(record, timestampMs) }.getOrNull()
            if (result != null) return result
        }
        return null
    }
}
