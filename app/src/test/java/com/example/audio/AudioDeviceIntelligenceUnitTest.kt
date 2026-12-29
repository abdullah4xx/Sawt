package com.example.audio

import com.example.audio.bluetooth.BatteryReliability
import com.example.audio.bluetooth.BatterySource
import com.example.audio.bluetooth.FastPairBatteryProtocolPlugin
import com.example.audio.bluetooth.ProximityPairingProtocolPlugin
import com.example.audio.visual.AudioDeviceVisualCategory
import com.example.audio.visual.DeviceClassificationHint
import com.example.audio.visual.DeviceVisualResolver
import com.example.audio.visual.VisualMatchConfidence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioDeviceIntelligenceUnitTest {
    @Test
    fun visualResolver_coversAll14GalleryCategories() {
        assertEquals(14, AudioDeviceVisualCategory.galleryCategories.size)
    }

    @Test
    fun visualResolver_respectsUserOverrideFirst() {
        val hint = DeviceClassificationHint(
            normalizedName = "studio headphones",
            userOverride = AudioDeviceVisualCategory.SPEAKER,
        )
        val spec = DeviceVisualResolver.resolve(hint)
        assertEquals(AudioDeviceVisualCategory.SPEAKER, spec.category)
        assertEquals(VisualMatchConfidence.HIGH, spec.confidence)
    }

    @Test
    fun visualResolver_mapsFormFactorsAndFallbackHonestly() {
        assertEquals(
            AudioDeviceVisualCategory.BONE_CONDUCTION,
            DeviceVisualResolver.resolve(DeviceClassificationHint("bone conduction run")).category,
        )
        assertEquals(
            AudioDeviceVisualCategory.SMART_DISPLAY_CASE,
            DeviceVisualResolver.resolve(DeviceClassificationHint("smart display case")).category,
        )
        assertEquals(
            AudioDeviceVisualCategory.NECKBAND,
            DeviceVisualResolver.resolve(DeviceClassificationHint("sport neckband")).category,
        )
        assertEquals(
            AudioDeviceVisualCategory.OVER_EAR,
            DeviceVisualResolver.resolve(DeviceClassificationHint("wireless over-ear headset")).category,
        )
        val unknown = DeviceVisualResolver.resolve(DeviceClassificationHint("mystery-device-99"))
        assertEquals(AudioDeviceVisualCategory.FALLBACK_GENERIC, unknown.category)
        assertEquals(VisualMatchConfidence.FALLBACK, unknown.confidence)
    }

    @Test
    fun visualResolver_infersInEarTwsFromSeparateTelemetry() {
        val spec = DeviceVisualResolver.resolve(
            DeviceClassificationHint(
                normalizedName = "audio-01",
                hasSeparateBudTelemetry = true,
                hasCaseTelemetry = true,
            ),
        )
        assertEquals(AudioDeviceVisualCategory.TWS_IN_EAR, spec.category)
        assertTrue(spec.showCaseOverlay)
    }

    @Test
    fun proximityPairingParser_decodesBatteryChargingAndLidState() {
        // Public format: [type=0x07, len=0x19, 0x01, modelHi=0x0E, modelLo=0x20, status=0x2A,
        // pods=0x86 (80%, 60%), flagsCase=0x54 (first charging, case charging, 40%), lid=0x00 (open)]
        val payload = byteArrayOf(
            0x07, 0x19, 0x01, 0x0E, 0x20, 0x2A, 0x86.toByte(), 0x54, 0x00, 0x00, 0x00,
        )
        val frame = ProximityPairingProtocolPlugin.parseBytes(payload)
        assertNotNull(frame)
        assertEquals("stem_in_ear", frame!!.protocolSubHint)
        assertEquals(80, frame.leftBattery)
        assertEquals(60, frame.rightBattery)
        assertEquals(40, frame.caseBattery)
        assertEquals(true, frame.isLeftCharging)
        assertEquals(false, frame.isRightCharging)
        assertEquals(true, frame.isCaseCharging)
        assertEquals(true, frame.isCaseOpen)
        assertEquals(true, frame.leftInEar)
        assertEquals(true, frame.rightInEar)
        assertEquals(BatterySource.BLE_CONTINUITY_ADV, frame.source)
    }

    @Test
    fun proximityPairingParser_rejectsShortOrInvalidFrames() {
        assertNull(ProximityPairingProtocolPlugin.parseBytes(byteArrayOf(0x01, 0x02, 0x03)))
        assertNull(ProximityPairingProtocolPlugin.parseBytes(ByteArray(11) { 0x0F }))
    }

    @Test
    fun fastPairParser_decodesExactPercentAndChargingFlags() {
        // Header (len=3, type=3) -> 0x33, Left=0x80|85, Right=72, Case=0x80|50
        val data = byteArrayOf(0x33, (0x80 or 85).toByte(), 72, (0x80 or 50).toByte())
        val frame = FastPairBatteryProtocolPlugin.parseServiceData(data)
        assertNotNull(frame)
        assertEquals(85, frame!!.leftBattery)
        assertEquals(72, frame.rightBattery)
        assertEquals(50, frame.caseBattery)
        assertEquals(true, frame.isLeftCharging)
        assertEquals(false, frame.isRightCharging)
        assertEquals(true, frame.isCaseCharging)
        assertEquals(BatteryReliability.HIGH, frame.reliability)
        assertEquals(BatterySource.BLE_FAST_PAIR_ADV, frame.source)
    }

    @Test
    fun proximityPairingParser_suppressesFlagsForUnavailableUnits() {
        // pods=0x8F (left=80%, right=unavailable), flagsCase=0x7F (case=unavailable, charging bits set), lid=0x00
        val payload = byteArrayOf(
            0x07, 0x19, 0x01, 0x0E, 0x20, 0x2A, 0x8F.toByte(), 0x7F, 0x00, 0x00, 0x00,
        )
        val frame = ProximityPairingProtocolPlugin.parseBytes(payload)
        assertNotNull(frame)
        assertEquals(80, frame!!.leftBattery)
        assertNull(frame.rightBattery)
        assertNull(frame.caseBattery)
        assertEquals(true, frame.isLeftCharging)
        assertEquals(false, frame.isRightCharging)
        assertEquals(false, frame.isCaseCharging)
        assertNull(frame.isCaseOpen)
        assertEquals(true, frame.leftInEar)
        assertNull(frame.rightInEar)
    }

    @Test
    fun fastPairParser_handlesLeadingFlagsAndUnknownBytes() {
        // Leading flags byte 0x00, TLV header 0x33 (len=3, type=3), Left=0x80|65, Right=0xFF (unknown+chg bit), Case=0x7F (unknown)
        val data = byteArrayOf(0x00, 0x33, (0x80 or 65).toByte(), 0xFF.toByte(), 0x7F)
        val frame = FastPairBatteryProtocolPlugin.parseServiceData(data)
        assertNotNull(frame)
        assertEquals(65, frame!!.leftBattery)
        assertNull(frame.rightBattery)
        assertNull(frame.caseBattery)
        assertEquals(true, frame.isLeftCharging)
        assertEquals(false, frame.isRightCharging)
        assertEquals(false, frame.isCaseCharging)
        assertNull(FastPairBatteryProtocolPlugin.parseServiceData(byteArrayOf(0x33, 0x50)))
    }
}
