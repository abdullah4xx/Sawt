package com.example.audio.visual

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import dev.ggoggam.inklet.LocalInkletReduceMotion
import kotlin.math.PI
import kotlin.math.sin

/**
 * Continuous, battery-update-safe animation parameters shared by all 14 vector renderers.
 * Battery ticks update smooth animated progress without restarting the infinite breathing clock.
 */
@Immutable
data class DeviceAnimFrame(
    val appear: Float,
    val connected: Float,
    val lidOpen: Float,
    val budsLift: Float,
    val breathingPhase: Float,
    val chargePulse: Float,
    val lowBatteryPulse: Float,
    val interactionBounce: Float,
)

@Composable
fun rememberDeviceAnimFrame(
    state: DeviceVisualState,
    appearKey: Any,
): DeviceAnimFrame {
    val reduceMotion = LocalInkletReduceMotion.current

    val appear by animateFloatAsState(
        targetValue = 1f,
        animationSpec = if (reduceMotion) tween(1) else spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "dev_appear_$appearKey",
    )

    val connected by animateFloatAsState(
        targetValue = if (state.connected) 1f else 0f,
        animationSpec = if (reduceMotion) tween(1) else tween(
            durationMillis = 360,
            easing = CubicBezierEasing(0.2f, 0f, 0f, 1f),
        ),
        label = "dev_connected",
    )

    val lidOpen by animateFloatAsState(
        targetValue = if (state.isCaseOpen) 1f else 0f,
        animationSpec = if (reduceMotion) tween(1) else spring(
            dampingRatio = 0.62f,
            stiffness = 280f,
        ),
        label = "dev_lid_open",
    )

    val budsLift by animateFloatAsState(
        targetValue = when {
            state.earbudsOut && state.isCaseOpen -> 1f
            state.earbudsOut -> 0.85f
            state.isCaseOpen -> 0.25f
            else -> 0f
        },
        animationSpec = if (reduceMotion) tween(1) else spring(
            dampingRatio = 0.60f,
            stiffness = 240f,
        ),
        label = "dev_buds_lift",
    )

    val interactionBounce by animateFloatAsState(
        targetValue = state.interactivePulse,
        animationSpec = if (reduceMotion) tween(1) else spring(
            dampingRatio = 0.48f,
            stiffness = 380f,
        ),
        label = "dev_interact",
    )

    // Single stable infinite transition keyed strictly on reduceMotion so battery updates never reset it!
    val infiniteClock: State<Float> = if (reduceMotion) {
        remember { derivedStateOf { 0f } }
    } else {
        val transition = rememberInfiniteTransition(label = "dev_visual_clock")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "dev_clock_rad",
        )
    }

    val phase = infiniteClock.value
    val wave = (sin(phase.toDouble()) * 0.5 + 0.5).toFloat()
    val chargeWave = if (state.isAnyCharging) wave else 0f
    val lowWave = if (state.isLowBattery && state.connected) wave else 0f

    return DeviceAnimFrame(
        appear = appear,
        connected = connected,
        lidOpen = lidOpen,
        budsLift = budsLift,
        breathingPhase = if (state.connected && !reduceMotion) sin(phase.toDouble()).toFloat() else 0f,
        chargePulse = chargeWave,
        lowBatteryPulse = lowWave,
        interactionBounce = interactionBounce,
    )
}
