package com.example.audio.bluetooth

import android.bluetooth.le.ScanRecord
import android.os.ParcelUuid
import java.util.UUID

/**
 * Decoded telemetry returned by any pluggable Bluetooth protocol parser.
 * Returning null means the frame does not belong to this plugin or carries no valid telemetry.
 */
data class ParsedTelemetryFrame(
    val protocolFamily: String,
    val protocolSubHint: String? = null,
    val modelName: String? = null,
    val leftBattery: Int? = null,
    val rightBattery: Int? = null,
    val caseBattery: Int? = null,
    val mainBattery: Int? = null,
    val isLeftCharging: Boolean = false,
    val isRightCharging: Boolean = false,
    val isCaseCharging: Boolean = false,
    val isMainCharging: Boolean = false,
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
 * Clean-room parser for publicly documented Apple Continuity BLE Proximity Pairing broadcast frames
 * (Manufacturer ID 0x004C, message type 0x07) covering AirPods, AirPods Pro, AirPods Max, and Beats.
 * Strictly read-only, zero copied GPL code.
 */
object ProximityPairingProtocolPlugin : DeviceProtocolPlugin {
    override val id: String = "proximity_pairing_0x004c"
    const val FAMILY = "apple_continuity"
    const val MANUFACTURER_ID = 0x004C
    private const val MSG_TYPE_PROXIMITY_PAIRING = 0x07
    private const val MODE_PAIRING = 0x00
    private const val MODE_PAIRED = 0x01

    private data class AppleAudioModel(val displayName: String, val subHint: String, val isSingleUnit: Boolean = false)

    private val MODELS: Map<Int, AppleAudioModel> = mapOf(
        // AirPods
        0x0220 to AppleAudioModel("AirPods (1st gen)", "stem_open"),
        0x0F20 to AppleAudioModel("AirPods (2nd gen)", "stem_open"),
        0x1320 to AppleAudioModel("AirPods (3rd gen)", "stem_open"),
        0x1920 to AppleAudioModel("AirPods 4", "stem_open"),
        0x1B20 to AppleAudioModel("AirPods 4 (ANC)", "stem_open"),
        // AirPods Pro
        0x0E20 to AppleAudioModel("AirPods Pro", "stem_in_ear"),
        0x1420 to AppleAudioModel("AirPods Pro 2", "stem_in_ear"),
        0x2420 to AppleAudioModel("AirPods Pro 2 (USB-C)", "stem_in_ear"),
        0x2720 to AppleAudioModel("AirPods Pro 3", "stem_in_ear"),
        // AirPods Max
        0x0A20 to AppleAudioModel("AirPods Max", "over_ear", isSingleUnit = true),
        0x1F20 to AppleAudioModel("AirPods Max (USB-C)", "over_ear", isSingleUnit = true),
        // Beats
        0x0320 to AppleAudioModel("Powerbeats 3", "ear_hook", isSingleUnit = true),
        0x0520 to AppleAudioModel("BeatsX", "neckband", isSingleUnit = true),
        0x0620 to AppleAudioModel("Beats Solo3", "over_ear", isSingleUnit = true),
        0x0920 to AppleAudioModel("Beats Studio3", "over_ear", isSingleUnit = true),
        0x0B20 to AppleAudioModel("Powerbeats Pro", "ear_hook"),
        0x0C20 to AppleAudioModel("Beats Solo Pro", "over_ear", isSingleUnit = true),
        0x0D20 to AppleAudioModel("Powerbeats 4", "ear_hook", isSingleUnit = true),
        0x1020 to AppleAudioModel("Beats Flex", "neckband", isSingleUnit = true),
        0x1120 to AppleAudioModel("Beats Studio Buds", "stemless"),
        0x1220 to AppleAudioModel("Beats Fit Pro", "stemless"),
        0x1620 to AppleAudioModel("Beats Studio Buds+", "stemless"),
        0x1720 to AppleAudioModel("Beats Studio Pro", "over_ear", isSingleUnit = true),
        0x1820 to AppleAudioModel("Beats Solo Buds", "stemless"),
        0x2520 to AppleAudioModel("Beats Solo 4", "over_ear", isSingleUnit = true),
        0x2620 to AppleAudioModel("Powerbeats Pro 2", "ear_hook"),
    )

    override fun parseAdvertisement(record: ScanRecord, timestampMs: Long): ParsedTelemetryFrame? {
        val data = record.getManufacturerSpecificData(MANUFACTURER_ID) ?: return null
        return parseBytes(data)
    }

    internal fun parseBytes(data: ByteArray): ParsedTelemetryFrame? {
        // Apple Continuity packets can contain multiple TLV blocks inside manufacturer data.
        var offset = 0
        while (offset + 2 <= data.size) {
            val type = data[offset].toInt() and 0xFF
            val length = data[offset + 1].toInt() and 0xFF
            if (type == MSG_TYPE_PROXIMITY_PAIRING && length >= 9 && offset + 2 + length <= data.size) {
                val frame = parseProximityPayload(data, offset, length)
                if (frame != null) return frame
            }
            // Fallback for buffers without trailing padding matching exact length field
            if (type == MSG_TYPE_PROXIMITY_PAIRING && offset == 0 && data.size >= 11 && length >= 9) {
                return parseProximityPayload(data, 0, data.size - 2)
            }
            if (length <= 0) break
            offset += 2 + length
        }
        return null
    }

    private fun parseProximityPayload(data: ByteArray, start: Int, payloadLen: Int): ParsedTelemetryFrame? {
        if (start + 2 + payloadLen > data.size || payloadLen < 7) return null
        val mode = data[start + 2].toInt() and 0xFF
        val modelCode = ((data[start + 3].toInt() and 0xFF) shl 8) or (data[start + 4].toInt() and 0xFF)
        val model = MODELS[modelCode]

        return when (mode) {
            MODE_PAIRING -> parsePairingMode(data, start, payloadLen, model)
            MODE_PAIRED -> parsePairedMode(data, start, payloadLen, model)
            else -> null
        }
    }

    /** Mode 0x00 (lid open pairing broadcast): explicit byte indices 12=Right, 13=Left, 14=Case. */
    private fun parsePairingMode(
        data: ByteArray,
        start: Int,
        payloadLen: Int,
        model: AppleAudioModel?,
    ): ParsedTelemetryFrame? {
        if (payloadLen < 13 || start + 15 > data.size) return null
        val rightPct = decodeByteOrStep(data[start + 12].toInt() and 0xFF)
        val leftPct = decodeByteOrStep(data[start + 13].toInt() and 0xFF)
        val casePct = decodeByteOrStep(data[start + 14].toInt() and 0xFF)
        if (leftPct == null && rightPct == null && casePct == null) return null

        val isSingle = model?.isSingleUnit == true
        val mainPct = if (isSingle) (rightPct ?: leftPct ?: casePct) else null
        return ParsedTelemetryFrame(
            protocolFamily = FAMILY,
            protocolSubHint = model?.subHint,
            modelName = model?.displayName,
            leftBattery = if (isSingle) null else leftPct,
            rightBattery = if (isSingle) null else rightPct,
            caseBattery = if (isSingle) null else casePct,
            mainBattery = mainPct,
            isCaseOpen = if (!isSingle && casePct != null) true else null,
            source = BatterySource.BLE_CONTINUITY_ADV,
            reliability = BatteryReliability.MEDIUM,
        )
    }

    /** Mode 0x01 (paired status broadcast, standard 27-byte Continuity 0x07 frame). */
    private fun parsePairedMode(
        data: ByteArray,
        start: Int,
        payloadLen: Int,
        model: AppleAudioModel?,
    ): ParsedTelemetryFrame? {
        if (payloadLen < 7 || start + 9 > data.size) return null
        val statusByte = data[start + 5].toInt() and 0xFF
        val podsBatteryByte = data[start + 6].toInt() and 0xFF
        val flagsAndCaseByte = data[start + 7].toInt() and 0xFF
        val lidByte = data[start + 8].toInt() and 0xFF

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

        if (model != null && model.isSingleUnit) {
            val mainPct = rightPct ?: leftPct ?: casePct
            val mainChg = (rightPct != null && rightChg) || (leftPct != null && leftChg)
            return ParsedTelemetryFrame(
                protocolFamily = FAMILY,
                protocolSubHint = model.subHint,
                modelName = model.displayName,
                mainBattery = mainPct,
                isMainCharging = mainChg,
                source = BatterySource.BLE_CONTINUITY_ADV,
                reliability = BatteryReliability.MEDIUM,
            )
        }

        return ParsedTelemetryFrame(
            protocolFamily = FAMILY,
            protocolSubHint = model?.subHint,
            modelName = model?.displayName,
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

    /** Pairing mode may send raw 0..100 or 0..10 steps depending on firmware. */
    private fun decodeByteOrStep(raw: Int): Int? = when {
        raw == 0xFF || raw == 0x0F -> null
        raw in 0..10 -> raw * 10
        raw in 11..100 -> raw
        else -> null
    }
}

/**
 * Clean-room parser for standard public Google Fast Pair Battery Notification BLE frames (UUID 0xFE2C).
 * Supports both 3-slot TWS earbuds (Left / Right / Case) and 1-slot headsets (Main).
 */
object FastPairBatteryProtocolPlugin : DeviceProtocolPlugin {
    override val id: String = "fast_pair_0xfe2c"
    const val FAMILY = "fast_pair"
    val FAST_PAIR_UUID: ParcelUuid =
        ParcelUuid(UUID.fromString("0000FE2C-0000-1000-8000-00805F9B34FB"))

    override fun parseAdvertisement(record: ScanRecord, timestampMs: Long): ParsedTelemetryFrame? {
        val data = record.getServiceData(FAST_PAIR_UUID) ?: return null
        return parseServiceData(data)
    }

    internal fun parseServiceData(data: ByteArray): ParsedTelemetryFrame? {
        if (data.size < 2) return null
        // Account Key data starts with byte 0 = flags (0x00), then TLV blocks (len = high nibble, type = low nibble).
        var i = if ((data[0].toInt() and 0xFF) == 0x00) 1 else 0
        while (i < data.size) {
            val header = data[i].toInt() and 0xFF
            val len = (header shr 4) and 0x0F
            val type = header and 0x0F
            if (len == 0) {
                i += 1
                continue
            }
            if ((type == 0x03 || type == 0x04) && i + len < data.size) {
                if (len >= 3) {
                    val bLeft = data[i + 1].toInt() and 0xFF
                    val bRight = data[i + 2].toInt() and 0xFF
                    val bCase = data[i + 3].toInt() and 0xFF
                    val leftPct = (bLeft and 0x7F).takeIf { it in 0..100 }
                    val rightPct = (bRight and 0x7F).takeIf { it in 0..100 }
                    val casePct = (bCase and 0x7F).takeIf { it in 0..100 }
                    if (leftPct != null || rightPct != null || casePct != null) {
                        return ParsedTelemetryFrame(
                            protocolFamily = FAMILY,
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
                } else if (len == 1) {
                    val bMain = data[i + 1].toInt() and 0xFF
                    val mainPct = (bMain and 0x7F).takeIf { it in 0..100 }
                    if (mainPct != null) {
                        return ParsedTelemetryFrame(
                            protocolFamily = FAMILY,
                            mainBattery = mainPct,
                            isMainCharging = (bMain and 0x80) != 0,
                            source = BatterySource.BLE_FAST_PAIR_ADV,
                            reliability = BatteryReliability.HIGH,
                        )
                    }
                }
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
