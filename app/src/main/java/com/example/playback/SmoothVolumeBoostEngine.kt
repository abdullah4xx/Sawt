package com.example.playback

import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.media3.common.C

/**
 * Smooth, anti-clipping volume boost processor for Sawt.
 *
 * Uses a multi-stage mastering chain on Android 9+ ([DynamicsProcessing]):
 * - Subtle Pre-EQ that keeps sub-bass rumble controlled and upper highs silky (prevents harshness).
 * - 3-band soft-knee Multi-Band Compressor that lifts quiet detail smoothly without crushing peaks.
 * - Lookahead-style safety Limiter at -1.2 dBFS so 150%–400% Ultra never digitally clips.
 *
 * Falls back cleanly to a conservatively scaled [LoudnessEnhancer] on older APIs or devices where
 * the audio HAL does not expose [DynamicsProcessing].
 */
internal class SmoothVolumeBoostEngine {
    internal data class SmoothBoostProfile(
        val boostPercent: Int,
        val inputGainDb: Float,
        val mbcRatio: Float,
        val mbcThresholdDb: Float,
        val mbcPreGainDb: Float,
        val mbcPostGainDb: Float,
        val subBassTrimDb: Float,
        val warmthBoostDb: Float,
        val presenceBoostDb: Float,
        val highShelfSmoothDb: Float,
        val limiterThresholdDb: Float,
        val fallbackMillibels: Int,
    )

    private var boundSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var dynamicsProcessing: DynamicsProcessing? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var dynamicsUnavailableForSession = false

    fun apply(audioSessionId: Int, boostPercent: Float) {
        val clamped = boostPercent.coerceIn(100f, 400f)
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) return

        if (boundSessionId != audioSessionId) {
            releaseEffectsOnly()
            boundSessionId = audioSessionId
            dynamicsUnavailableForSession = false
        }

        val profile = profileForBoost(clamped)
        if (clamped <= 100.5f) {
            runCatching { dynamicsProcessing?.enabled = false }
            runCatching {
                loudnessEnhancer?.apply {
                    setTargetGain(0)
                    enabled = false
                }
            }
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && !dynamicsUnavailableForSession) {
            val appliedDynamics = runCatching { applyDynamicsProcessing(audioSessionId, profile) }.getOrElse { false }
            if (appliedDynamics) {
                runCatching {
                    loudnessEnhancer?.apply {
                        setTargetGain(0)
                        enabled = false
                    }
                }
                return
            }
            dynamicsUnavailableForSession = true
        }

        runCatching {
            val enhancer =
                loudnessEnhancer ?: LoudnessEnhancer(audioSessionId).also { loudnessEnhancer = it }
            enhancer.setTargetGain(profile.fallbackMillibels)
            enhancer.enabled = true
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun applyDynamicsProcessing(audioSessionId: Int, profile: SmoothBoostProfile): Boolean {
        val dp =
            dynamicsProcessing ?: run {
                val config =
                    DynamicsProcessing.Config.Builder(
                        DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                        /* channelCount = */ 2,
                        /* preEqInUse = */ true,
                        /* preEqBandCount = */ 4,
                        /* mbcInUse = */ true,
                        /* mbcBandCount = */ 3,
                        /* postEqInUse = */ false,
                        /* postEqBandCount = */ 0,
                        /* limiterInUse = */ true,
                    ).build()
                DynamicsProcessing(0, audioSessionId, config).also { dynamicsProcessing = it }
            }

        dp.setInputGainAllChannelsTo(profile.inputGainDb)

        val preEq =
            DynamicsProcessing.Eq(true, true, 4).apply {
                setBand(0, DynamicsProcessing.EqBand(true, 85f, profile.subBassTrimDb))
                setBand(1, DynamicsProcessing.EqBand(true, 320f, profile.warmthBoostDb))
                setBand(2, DynamicsProcessing.EqBand(true, 3200f, profile.presenceBoostDb))
                setBand(3, DynamicsProcessing.EqBand(true, 14000f, profile.highShelfSmoothDb))
            }
        dp.setPreEqAllChannelsTo(preEq)

        val mbc =
            DynamicsProcessing.Mbc(true, true, 3).apply {
                setBand(
                    0,
                    DynamicsProcessing.MbcBand(
                        /* enabled = */ true,
                        /* cutoffFrequency = */ 250f,
                        /* attackTime = */ 14f,
                        /* releaseTime = */ 150f,
                        /* ratio = */ profile.mbcRatio,
                        /* threshold = */ profile.mbcThresholdDb + 1.5f,
                        /* kneeWidth = */ 8f,
                        /* noiseGateThreshold = */ -85f,
                        /* expanderRatio = */ 1f,
                        /* preGain = */ profile.mbcPreGainDb * 0.85f,
                        /* postGain = */ profile.mbcPostGainDb * 0.85f,
                    ),
                )
                setBand(
                    1,
                    DynamicsProcessing.MbcBand(
                        /* enabled = */ true,
                        /* cutoffFrequency = */ 3200f,
                        /* attackTime = */ 10f,
                        /* releaseTime = */ 130f,
                        /* ratio = */ profile.mbcRatio,
                        /* threshold = */ profile.mbcThresholdDb,
                        /* kneeWidth = */ 8f,
                        /* noiseGateThreshold = */ -85f,
                        /* expanderRatio = */ 1f,
                        /* preGain = */ profile.mbcPreGainDb,
                        /* postGain = */ profile.mbcPostGainDb,
                    ),
                )
                setBand(
                    2,
                    DynamicsProcessing.MbcBand(
                        /* enabled = */ true,
                        /* cutoffFrequency = */ 20000f,
                        /* attackTime = */ 8f,
                        /* releaseTime = */ 115f,
                        /* ratio = */ (profile.mbcRatio + 0.15f),
                        /* threshold = */ profile.mbcThresholdDb - 0.5f,
                        /* kneeWidth = */ 8f,
                        /* noiseGateThreshold = */ -85f,
                        /* expanderRatio = */ 1f,
                        /* preGain = */ profile.mbcPreGainDb * 0.9f,
                        /* postGain = */ profile.mbcPostGainDb * 0.85f,
                    ),
                )
            }
        dp.setMbcAllChannelsTo(mbc)

        val limiter =
            DynamicsProcessing.Limiter(
                /* inUse = */ true,
                /* enabled = */ true,
                /* linkGroup = */ 0,
                /* attackTime = */ 2f,
                /* releaseTime = */ 85f,
                /* ratio = */ 10f,
                /* threshold = */ profile.limiterThresholdDb,
                /* postGain = */ 0f,
            )
        dp.setLimiterAllChannelsTo(limiter)
        dp.enabled = true
        return true
    }

    fun release() {
        releaseEffectsOnly()
        boundSessionId = C.AUDIO_SESSION_ID_UNSET
        dynamicsUnavailableForSession = false
    }

    private fun releaseEffectsOnly() {
        runCatching { dynamicsProcessing?.release() }
        dynamicsProcessing = null
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
    }

    companion object {
        internal fun profileForBoost(boostPercent: Float): SmoothBoostProfile {
            val t = ((boostPercent.coerceIn(100f, 400f) - 100f) / 300f).coerceIn(0f, 1f)
            return SmoothBoostProfile(
                boostPercent = boostPercent.toInt().coerceIn(100, 400),
                inputGainDb = 4.5f * t,
                mbcRatio = 1.4f + 1.4f * t,
                mbcThresholdDb = -12f - 11f * t,
                mbcPreGainDb = 8.0f * t,
                mbcPostGainDb = 5.5f * t,
                subBassTrimDb = -1.6f * t,
                warmthBoostDb = 0.7f * t,
                presenceBoostDb = 1.1f * t,
                highShelfSmoothDb = -1.2f * t,
                limiterThresholdDb = -1.2f,
                fallbackMillibels = (1350f * t).toInt(),
            )
        }
    }
}
