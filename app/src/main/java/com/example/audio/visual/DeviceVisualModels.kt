package com.example.audio.visual

import androidx.annotation.StringRes
import com.example.R

/**
 * Complete catalog of 14 distinct original audio device hardware forms plus a clean fallback.
 * Completely independent from Bluetooth transport APIs so new shapes can be added without
 * modifying connection or battery logic.
 */
enum class AudioDeviceVisualCategory(
    @StringRes val labelRes: Int,
    val supportsCaseLid: Boolean,
    val isDualUnit: Boolean,
    val materialFinish: DeviceMaterialFinish,
) {
    TWS_OPEN(
        labelRes = R.string.dev_cat_tws_open,
        supportsCaseLid = true,
        isDualUnit = true,
        materialFinish = DeviceMaterialFinish.CERAMIC_SATIN,
    ),
    TWS_IN_EAR(
        labelRes = R.string.dev_cat_tws_in_ear,
        supportsCaseLid = true,
        isDualUnit = true,
        materialFinish = DeviceMaterialFinish.MATTE_SOFT,
    ),
    STEMLESS(
        labelRes = R.string.dev_cat_stemless,
        supportsCaseLid = true,
        isDualUnit = true,
        materialFinish = DeviceMaterialFinish.PEBBLE_SATIN,
    ),
    STEM_STYLE(
        labelRes = R.string.dev_cat_stem_style,
        supportsCaseLid = true,
        isDualUnit = true,
        materialFinish = DeviceMaterialFinish.CERAMIC_SATIN,
    ),
    OPEN_EAR(
        labelRes = R.string.dev_cat_open_ear,
        supportsCaseLid = true,
        isDualUnit = true,
        materialFinish = DeviceMaterialFinish.ANODIZED_METAL,
    ),
    EAR_HOOK(
        labelRes = R.string.dev_cat_ear_hook,
        supportsCaseLid = false,
        isDualUnit = true,
        materialFinish = DeviceMaterialFinish.SPORT_POLYMER,
    ),
    BONE_CONDUCTION(
        labelRes = R.string.dev_cat_bone_conduction,
        supportsCaseLid = false,
        isDualUnit = false,
        materialFinish = DeviceMaterialFinish.SPORT_POLYMER,
    ),
    OVER_EAR(
        labelRes = R.string.dev_cat_over_ear,
        supportsCaseLid = false,
        isDualUnit = false,
        materialFinish = DeviceMaterialFinish.ANODIZED_METAL,
    ),
    ON_EAR(
        labelRes = R.string.dev_cat_on_ear,
        supportsCaseLid = false,
        isDualUnit = false,
        materialFinish = DeviceMaterialFinish.MATTE_SOFT,
    ),
    NECKBAND(
        labelRes = R.string.dev_cat_neckband,
        supportsCaseLid = false,
        isDualUnit = false,
        materialFinish = DeviceMaterialFinish.SPORT_POLYMER,
    ),
    SPEAKER(
        labelRes = R.string.dev_cat_speaker,
        supportsCaseLid = false,
        isDualUnit = false,
        materialFinish = DeviceMaterialFinish.ACOUSTIC_FABRIC,
    ),
    CHARGING_CASE(
        labelRes = R.string.dev_cat_charging_case,
        supportsCaseLid = true,
        isDualUnit = false,
        materialFinish = DeviceMaterialFinish.PEBBLE_SATIN,
    ),
    SMART_DISPLAY_CASE(
        labelRes = R.string.dev_cat_smart_display_case,
        supportsCaseLid = true,
        isDualUnit = false,
        materialFinish = DeviceMaterialFinish.ANODIZED_METAL,
    ),
    SPECIALTY(
        labelRes = R.string.dev_cat_specialty,
        supportsCaseLid = false,
        isDualUnit = true,
        materialFinish = DeviceMaterialFinish.ANODIZED_METAL,
    ),
    FALLBACK_GENERIC(
        labelRes = R.string.dev_cat_generic,
        supportsCaseLid = false,
        isDualUnit = false,
        materialFinish = DeviceMaterialFinish.MATTE_SOFT,
    );

    companion object {
        /** The 14 distinct hardware categories shown in the Visual Library gallery. */
        val galleryCategories: List<AudioDeviceVisualCategory> =
            entries.filter { it != FALLBACK_GENERIC }
    }
}

/** Material finish cues so hardware surfaces do not all look identically glossy. */
enum class DeviceMaterialFinish {
    CERAMIC_SATIN,
    MATTE_SOFT,
    PEBBLE_SATIN,
    SPORT_POLYMER,
    ANODIZED_METAL,
    ACOUSTIC_FABRIC,
}

enum class VisualMatchConfidence {
    HIGH,
    MEDIUM,
    FALLBACK,
}

/**
 * Neutral transport-agnostic hint passed into [DeviceVisualResolver].
 * Contains zero Android Bluetooth SDK types so the visual module stays pure.
 */
data class DeviceClassificationHint(
    val normalizedName: String,
    val majorDeviceClass: Int = 0,
    val deviceClass: Int = 0,
    val audioOutputType: Int = 0,
    val protocolSubHint: String? = null,
    val hasSeparateBudTelemetry: Boolean = false,
    val hasCaseTelemetry: Boolean = false,
    val userOverride: AudioDeviceVisualCategory? = null,
)

data class DeviceVisualSpec(
    val category: AudioDeviceVisualCategory,
    val confidence: VisualMatchConfidence,
    val variantIndex: Int = 0,
    val showCaseOverlay: Boolean = false,
)

/**
 * Live state driving the animation engine and indicators of a rendered audio device.
 */
data class DeviceVisualState(
    val connected: Boolean = true,
    val isCaseOpen: Boolean = false,
    val earbudsOut: Boolean = true,
    val leftBattery: Int? = null,
    val rightBattery: Int? = null,
    val caseBattery: Int? = null,
    val mainBattery: Int? = null,
    val isLeftCharging: Boolean = false,
    val isRightCharging: Boolean = false,
    val isCaseCharging: Boolean = false,
    val isMainCharging: Boolean = false,
    val lowBatteryThreshold: Int = 20,
    val interactivePulse: Float = 0f,
) {
    val isAnyCharging: Boolean
        get() = isLeftCharging || isRightCharging || isCaseCharging || isMainCharging

    val lowestBattery: Int?
        get() = listOfNotNull(leftBattery, rightBattery, caseBattery, mainBattery).minOrNull()

    val isLowBattery: Boolean
        get() = lowestBattery?.let { it in 0..lowBatteryThreshold } == true
}
