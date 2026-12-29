package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Minimal static state holder for Blur Theme backdrop composition.
 */
@Stable
class BlurAmbientState(
    val phaseA: State<Float>,
    val phaseB: State<Float>,
    val phaseC: State<Float>,
    val phaseD: State<Float>,
    val colorShift: State<Float>,
)

@Composable
fun rememberBlurAmbientState(active: Boolean): BlurAmbientState {
    return remember {
        val zero = mutableFloatStateOf(0f)
        BlurAmbientState(zero, zero, zero, zero, zero)
    }
}

/**
 * Clean Nordic frosted studio backdrop for Blur Theme across Light and Dark modes,
 * with subtle cool-mist light blooms so Haze blur surfaces have soft tonal depth even at rest.
 */
@Composable
fun BlurAmbientBackdrop(
    ambientState: BlurAmbientState?,
    modifier: Modifier = Modifier,
) {
    val d = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
    val topTone = lerp(Color(0xFFF3F5FA), Color(0xFF0A0C12), d)
    val bottomTone = lerp(Color(0xFFE9EDF5), Color(0xFF111520), d)
    val upperBloom = lerp(Color(0xFFFFFFFF), Color(0xFF1A2942), d)
    val lowerBloom = lerp(Color(0xFFDCE6F7), Color(0xFF131D30), d)

    Box(
        modifier =
            modifier
                .background(Brush.verticalGradient(listOf(topTone, bottomTone)))
                .background(
                    Brush.radialGradient(
                        colors = listOf(upperBloom.copy(alpha = if (d < 0.5f) 0.72f else 0.45f), Color.Transparent),
                        center = Offset(160f, 220f),
                        radius = 860f,
                    ),
                )
                .background(
                    Brush.radialGradient(
                        colors = listOf(lowerBloom.copy(alpha = if (d < 0.5f) 0.48f else 0.34f), Color.Transparent),
                        center = Offset(820f, 1450f),
                        radius = 780f,
                    ),
                ),
    )
}
