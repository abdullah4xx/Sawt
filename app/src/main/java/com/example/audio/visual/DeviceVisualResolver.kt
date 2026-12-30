package com.example.audio.visual

/**
 * Resolves any discovered audio hardware hint into a best-fit original visual model.
 * Uses honest confidence tiers and never pretends an unknown product is a specific model.
 */
object DeviceVisualResolver {
    // Standard Android BluetoothClass.Device constants duplicated numerically to keep this
    // module completely independent of Android Bluetooth SDK imports.
    private const val MAJOR_AUDIO_VIDEO = 0x0400
    private const val AV_WEARABLE_HEADSET = 0x0404
    private const val AV_HANDSFREE = 0x0408
    private const val AV_LOUDSPEAKER = 0x0414
    private const val AV_PORTABLE_AUDIO = 0x041C
    private const val AV_HEADPHONES = 0x0418
    private const val AV_HIFI_AUDIO = 0x0428
    private const val AV_CAR_AUDIO = 0x0420

    fun resolve(hint: DeviceClassificationHint): DeviceVisualSpec {
        // 1. Honor explicit user override first.
        hint.userOverride?.let { override ->
            return DeviceVisualSpec(
                category = override,
                confidence = VisualMatchConfidence.HIGH,
                showCaseOverlay = hint.hasCaseTelemetry && override.supportsCaseLid,
            )
        }

        val name = hint.normalizedName.lowercase()
        val proto = hint.protocolSubHint?.lowercase().orEmpty()

        // 2. Protocol-level geometric sub-hint (neutral generic form factor tags only).
        when (proto) {
            "over_ear" -> return spec(AudioDeviceVisualCategory.OVER_EAR, VisualMatchConfidence.HIGH, false)
            "stem_in_ear" -> return spec(AudioDeviceVisualCategory.TWS_IN_EAR, VisualMatchConfidence.HIGH, hint.hasCaseTelemetry)
            "stem_open" -> return spec(AudioDeviceVisualCategory.STEM_STYLE, VisualMatchConfidence.HIGH, hint.hasCaseTelemetry)
            "ear_hook" -> return spec(AudioDeviceVisualCategory.EAR_HOOK, VisualMatchConfidence.HIGH, false)
            "stemless" -> return spec(AudioDeviceVisualCategory.STEMLESS, VisualMatchConfidence.HIGH, hint.hasCaseTelemetry)
        }

        // 3. Neutral keyword heuristics (form factor descriptors — no logos or fake brand claims).
        val categoryByKeyword = matchFormFactorKeywords(name)
        if (categoryByKeyword != null) {
            return spec(
                category = categoryByKeyword,
                confidence = if (hint.hasSeparateBudTelemetry && categoryByKeyword.isDualUnit) {
                    VisualMatchConfidence.HIGH
                } else {
                    VisualMatchConfidence.MEDIUM
                },
                showCase = hint.hasCaseTelemetry && categoryByKeyword.supportsCaseLid,
            )
        }

        // 4. Separate Left/Right or Case telemetry strongly implies TWS earbuds.
        if (hint.hasSeparateBudTelemetry || hint.hasCaseTelemetry) {
            return spec(
                category = AudioDeviceVisualCategory.TWS_IN_EAR,
                confidence = VisualMatchConfidence.MEDIUM,
                showCase = hint.hasCaseTelemetry,
            )
        }

        // 5. Standard Bluetooth Class of Device mapping.
        if (hint.majorDeviceClass == MAJOR_AUDIO_VIDEO || hint.deviceClass in AV_WEARABLE_HEADSET..AV_HIFI_AUDIO) {
            return when (hint.deviceClass) {
                AV_LOUDSPEAKER, AV_PORTABLE_AUDIO, AV_HIFI_AUDIO, AV_CAR_AUDIO ->
                    spec(AudioDeviceVisualCategory.SPEAKER, VisualMatchConfidence.MEDIUM, false)
                AV_HEADPHONES ->
                    spec(AudioDeviceVisualCategory.OVER_EAR, VisualMatchConfidence.MEDIUM, false)
                AV_WEARABLE_HEADSET, AV_HANDSFREE ->
                    spec(AudioDeviceVisualCategory.TWS_OPEN, VisualMatchConfidence.MEDIUM, false)
                else ->
                    spec(AudioDeviceVisualCategory.FALLBACK_GENERIC, VisualMatchConfidence.FALLBACK, false)
            }
        }

        // 6. Clean fallback for completely unidentifiable audio devices.
        return spec(AudioDeviceVisualCategory.FALLBACK_GENERIC, VisualMatchConfidence.FALLBACK, false)
    }

    private fun matchFormFactorKeywords(name: String): AudioDeviceVisualCategory? =
        when {
            name.containsAny("screen", "smart case", "display case", "touch case", "tour pro") ->
                AudioDeviceVisualCategory.SMART_DISPLAY_CASE
            name.containsAny("case", "charging box") ->
                AudioDeviceVisualCategory.CHARGING_CASE
            name.containsAny("bone", "openrun", "openmove", "aeropex", "shokz", "aftershokz", "conduction") ->
                AudioDeviceVisualCategory.BONE_CONDUCTION
            name.containsAny("open ear", "open-ear", "clip", "earcuff", "freeclip", "ultra open", "aero") ->
                AudioDeviceVisualCategory.OPEN_EAR
            name.containsAny("neckband", "collar", "bulle", "u flex", "wi-c", "wi-1000", "beats flex", "beatsx") ->
                AudioDeviceVisualCategory.NECKBAND
            name.containsAny("hook", "sport", "powerbeats", "openfit", "arc", "wing") ->
                AudioDeviceVisualCategory.EAR_HOOK
            name.containsAny("speaker", "soundbar", "boom", "charge ", "flip ", "xtreme", "emberton", "roam", "motion", "soundlink", "srs-", "megaboom", "pill") ->
                AudioDeviceVisualCategory.SPEAKER
            name.containsAny("on-ear", "on ear", "solo3", "solo 4", "solo pro", "major ", "koss", "porta pro", "pxc", "compact head") ->
                AudioDeviceVisualCategory.ON_EAR
            name.containsAny("airpods max", "over-ear", "over ear", "max", "wh-", "xm3", "xm4", "xm5", "xm6", "qc", "quietcomfort", "momentum", "hd ", "studio3", "studio pro", "headphone", "headset", "space q", "space one", "ath-", "dt ") ->
                AudioDeviceVisualCategory.OVER_EAR
            name.containsAny("live", "bean", "dot", "fe", "wf-", "linkbuds", "qc ultra ear", "bose ear", "momentum tw", "stemless", "galaxy buds2", "galaxy buds+", "buds live", "beats fit pro", "studio buds", "solo buds") ->
                AudioDeviceVisualCategory.STEMLESS
            name.containsAny("airpods pro", "pro", "in-ear", "in ear", "buds3", "liberty", "anc", "freebuds", "ear (", "ear(1)", "ear(2)", "ear (a)") ->
                AudioDeviceVisualCategory.TWS_IN_EAR
            name.containsAny("airpod", "airpods", "stem", "pod") ->
                AudioDeviceVisualCategory.STEM_STYLE
            name.containsAny("hybrid", "dual driver", "iem", "monitor", "custom") ->
                AudioDeviceVisualCategory.SPECIALTY
            name.containsAny("tws", "bud", "earbud", "earphone") ->
                AudioDeviceVisualCategory.TWS_OPEN
            else -> null
        }

    private fun String.containsAny(vararg tokens: String): Boolean =
        tokens.any { contains(it) }

    private fun spec(
        category: AudioDeviceVisualCategory,
        confidence: VisualMatchConfidence,
        showCase: Boolean,
    ): DeviceVisualSpec = DeviceVisualSpec(
        category = category,
        confidence = confidence,
        showCaseOverlay = showCase,
    )
}
